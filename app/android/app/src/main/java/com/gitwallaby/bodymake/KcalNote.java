package com.gitwallaby.bodymake;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Build;
import java.util.Calendar;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * 入力欄つきの食事の通知。決めた時刻に出し、通知欄の中で「食品 成分 数値 単位」を空白で区切って入れられる(数字だけならカロリー)。通知そのものを押すと、同じ4つの欄の小さな窓(KcalActivity)が出る。どちらもアプリ本体は開かない。
 * 予約の1件 = { id, h, m, wd(0=毎日、1=日〜7=土), title, body }。スマホの再起動・時刻の変更・アプリの更新のあとは KcalReceiver が組み直す。
 */
final class KcalNote {
    static final String FIRE = "com.gitwallaby.bodymake.KCAL_FIRE";
    static final String REPLY = "com.gitwallaby.bodymake.KCAL_REPLY";
    static final String INPUT = "kcal";
    static final String ID = "id";
    private static final String PREF = "bm_quick_plan";
    private static final String ITEMS = "items";
    private static final String TAG = "kcal";
    private static final String CHANNEL = "daily"; // ページの通知(Notifier)と同じ種類

    private KcalNote() {}

    private static SharedPreferences pref(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    private static JSONArray items(Context c) {
        try {
            return new JSONArray(pref(c).getString(ITEMS, "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    static JSONObject find(Context c, int id) {
        JSONArray a = items(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject x = a.optJSONObject(i);
            if (x != null && x.optInt(ID, -1) == id) return x;
        }
        return null;
    }

    /** 予約を、渡された一覧と同じにする */
    static synchronized void plan(Context c, JSONArray next) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        JSONArray old = items(c);
        for (int i = 0; i < old.length(); i++) {
            JSONObject x = old.optJSONObject(i);
            if (x != null) am.cancel(fire(c, x.optInt(ID)));
        }
        pref(c).edit().putString(ITEMS, next.toString()).commit();
        arm(c);
    }

    /** 全部の予約を、次の時刻で組み直す */
    static synchronized void arm(Context c) {
        JSONArray a = items(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject x = a.optJSONObject(i);
            if (x != null) arm(c, x);
        }
    }

    static void arm(Context c, JSONObject x) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        long at = next(x.optInt("h"), x.optInt("m"), x.optInt("wd"), Calendar.getInstance());
        PendingIntent pi = fire(c, x.optInt(ID));
        // 正確な時刻の許可が無ければ、少しずれる予約にする(設定画面は開かない)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
    }

    /** now より後で、いちばん近い「曜日 wd(0=毎日)の h 時 m 分」 */
    static long next(int h, int m, int wd, Calendar now) {
        Calendar t = (Calendar) now.clone();
        t.set(Calendar.HOUR_OF_DAY, h);
        t.set(Calendar.MINUTE, m);
        t.set(Calendar.SECOND, 0);
        t.set(Calendar.MILLISECOND, 0);
        for (int i = 0; i < 8; i++) {
            if (t.after(now) && (wd == 0 || t.get(Calendar.DAY_OF_WEEK) == wd)) break;
            t.add(Calendar.DAY_OF_MONTH, 1);
        }
        return t.getTimeInMillis();
    }

    private static PendingIntent fire(Context c, int id) {
        Intent i = new Intent(c, KcalReceiver.class).setAction(FIRE).setData(Uri.parse("bmkcal://fire/" + id)).putExtra(ID, id);
        return PendingIntent.getBroadcast(c, id, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** 通知を出す(同じ番号なら置き換える)。text が null なら決めた文面、alert=音などで知らせるか */
    static void show(Context c, JSONObject x, String text, boolean alert) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm.getNotificationChannel(CHANNEL) == null) nm.createNotificationChannel(new NotificationChannel(CHANNEL, c.getString(R.string.note_channel), NotificationManager.IMPORTANCE_HIGH));
        int id = x.optInt(ID);
        // 入力欄の答えは、この部品だけに届く(宛先を決めた知らせ)。答えを書き足せるように、これだけは書き換え可にする
        Intent r = new Intent(c, KcalReceiver.class).setAction(REPLY).setData(Uri.parse("bmkcal://reply/" + id)).putExtra(ID, id);
        int mutable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ? PendingIntent.FLAG_MUTABLE : 0;
        PendingIntent reply = PendingIntent.getBroadcast(c, id, r, PendingIntent.FLAG_UPDATE_CURRENT | mutable);
        Notification.Action act = new Notification.Action.Builder(Icon.createWithResource(c, R.drawable.ic_stat_bm), c.getString(R.string.kcal_action), reply)
                .addRemoteInput(new RemoteInput.Builder(INPUT).setLabel(c.getString(R.string.kcal_label)).build())
                .build();
        Intent open = new Intent(c, KcalActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent tap = PendingIntent.getActivity(c, 2, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        String body = text == null ? x.optString("body") : text;
        Notification n = new Notification.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_bm)
                .setContentTitle(x.optString("title"))
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body)) // 長い名前も折り返して全部読める
                .setContentIntent(tap)
                .setAutoCancel(true)
                .setOnlyAlertOnce(!alert)
                .addAction(act)
                .build();
        nm.notify(TAG, id, n);
    }
}
