package com.gitwallaby.bodymake;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Build;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * トレの計画のリマインド通知と、その『これから』『途中』『達成』『修正』。中身(いつ・何を)はページの部品 TrainNote が作り、BmQuick.train() で渡す。
 * items = 通知の予約 [{ id, at(ミリ秒), date, title, body }] / days = 日ごとの計画 [{ date, title, body, st(進み), note(進みの文) }](ウィジェット『計画』も使う)
 * Android の通知に並ぶボタンは3つまでなので、『これから』『途中』『達成』をボタンにし、通知そのものを押すと『修正』(アプリのその日の計画)が開く。
 */
final class TrainNote {
    static final String FIRE = "com.gitwallaby.bodymake.TRAIN_FIRE";
    static final String MARK = "com.gitwallaby.bodymake.TRAIN_MARK";
    static final String ID = "id";
    static final String DATE = "date";
    static final String ST = "st";
    static final String GO = "go";
    static final String PART = "part";
    static final String DONE = "done";
    private static final String PREF = "bm_train_plan";
    private static final String ITEMS = "items";
    private static final String DAYS = "days";
    private static final String TAG = "train";
    private static final String CHANNEL = "daily"; // ページの通知(Notifier)と同じ種類

    private TrainNote() {}

    private static SharedPreferences pref(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    private static JSONArray read(Context c, String key) {
        try {
            return new JSONArray(pref(c).getString(key, "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    private static JSONObject find(JSONArray a, String key, String v) {
        for (int i = 0; i < a.length(); i++) {
            JSONObject x = a.optJSONObject(i);
            if (x != null && v.equals(x.optString(key))) return x;
        }
        return null;
    }

    static String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    /** その日の計画。渡されていない日は null */
    static JSONObject day(Context c, String date) {
        return find(read(c, DAYS), DATE, date);
    }

    /** 予約と日ごとの計画を、渡された中身と同じにする */
    static synchronized void plan(Context c, JSONArray items, JSONArray days) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        JSONArray old = read(c, ITEMS);
        for (int i = 0; i < old.length(); i++) {
            JSONObject x = old.optJSONObject(i);
            if (x != null) am.cancel(fire(c, x.optInt(ID)));
        }
        pref(c).edit().putString(ITEMS, items.toString()).putString(DAYS, days.toString()).commit();
        arm(c);
        PlanWidget.refresh(c);
    }

    /** まだ来ていない時刻の予約を、全部組み直す */
    static synchronized void arm(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        // 正確な時刻の許可が無ければ、少しずれる予約にする(設定画面は開かない)
        boolean exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms();
        JSONArray a = read(c, ITEMS);
        long now = System.currentTimeMillis();
        for (int i = 0; i < a.length(); i++) {
            JSONObject x = a.optJSONObject(i);
            if (x == null || x.optLong("at") <= now) continue;
            PendingIntent pi = fire(c, x.optInt(ID));
            if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, x.optLong("at"), pi);
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, x.optLong("at"), pi);
        }
    }

    private static PendingIntent fire(Context c, int id) {
        Intent i = new Intent(c, TrainReceiver.class).setAction(FIRE).setData(Uri.parse("bmtrain://fire/" + id)).putExtra(ID, id);
        return PendingIntent.getBroadcast(c, id, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** 『これから』『途中』『達成』を押したとき。from = 通知とウィジェットで分ける(出したときの日付が混ざらないように) */
    static PendingIntent mark(Context c, String from, String date, String st) {
        Intent i = new Intent(c, TrainReceiver.class).setAction(MARK).setData(Uri.parse("bmtrain://mark/" + from + "/" + date + "/" + st)).putExtra(DATE, date).putExtra(ST, st);
        return PendingIntent.getBroadcast(c, 0, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** 『修正』: アプリの、その日の計画の画面 */
    static PendingIntent fix(Context c, String date) {
        Intent i = new Intent(c, MainActivity.class).setAction("com.gitwallaby.bodymake.PLAN." + date).putExtra(BmOpenPlugin.EXTRA, "plan").putExtra(BmOpenPlugin.DATE, date).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(c, 5, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** 時刻が来た。もう『これから』『途中』『達成』のどれかを押した日は出さない */
    static void fired(Context c, int id) {
        JSONObject x = find(read(c, ITEMS), ID, String.valueOf(id));
        if (x == null) return; // 予約を消したあとに届いた分
        String date = x.optString(DATE);
        JSONObject d = day(c, date);
        if (d != null && d.optString(ST).length() > 0) return;
        show(c, date, x.optString("title"), x.optString("body"), true);
    }

    /** 押したものを置き場に入れる(次にアプリを開いたときに記録に入る)。通知とウィジェットの表示も合わせる */
    static void marked(Context c, String date, String st) {
        try {
            if (!QuickKcal.add(c, new JSONObject().put("type", "train").put(DATE, date).put(ST, st))) return;
        } catch (JSONException e) {
            return;
        }
        String label = c.getString(GO.equals(st) ? R.string.plan_started : DONE.equals(st) ? R.string.plan_done : R.string.plan_part);
        String note = label + " " + new SimpleDateFormat("HH:mm", Locale.US).format(new Date());
        String title = c.getString(R.string.widget_plan);
        synchronized (TrainNote.class) {
            JSONArray a = read(c, DAYS);
            JSONObject d = find(a, DATE, date);
            if (d != null) {
                try {
                    d.put(ST, st).put("note", note);
                } catch (JSONException e) {
                    return;
                }
                if (d.optString("title").length() > 0) title += ": " + d.optString("title");
                pref(c).edit().putString(DAYS, a.toString()).commit();
            }
        }
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (DONE.equals(st)) nm.cancel(TAG + date, 1);
        else if (showing(nm, date)) show(c, date, title, note, false);
        PlanWidget.refresh(c);
    }

    private static boolean showing(NotificationManager nm, String date) {
        for (android.service.notification.StatusBarNotification n : nm.getActiveNotifications()) if ((TAG + date).equals(n.getTag())) return true;
        return false;
    }

    private static Notification.Action act(Context c, String date, String st, int label) {
        return new Notification.Action.Builder(Icon.createWithResource(c, R.drawable.ic_stat_bm), c.getString(label), mark(c, "n", date, st)).build();
    }

    private static void show(Context c, String date, String title, String body, boolean alert) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm.getNotificationChannel(CHANNEL) == null) nm.createNotificationChannel(new NotificationChannel(CHANNEL, c.getString(R.string.note_channel), NotificationManager.IMPORTANCE_HIGH));
        nm.notify(TAG + date, 1, new Notification.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_bm)
                .setContentTitle(title)
                .setContentText(body)
                .setContentIntent(fix(c, date))
                .setAutoCancel(true)
                .setOnlyAlertOnce(!alert)
                .addAction(act(c, date, GO, R.string.plan_go))
                .addAction(act(c, date, PART, R.string.plan_part))
                .addAction(act(c, date, DONE, R.string.plan_done))
                .build());
    }
}
