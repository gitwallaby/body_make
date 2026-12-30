package com.gitwallaby.bodymake;

import android.app.RemoteInput;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import org.json.JSONException;
import org.json.JSONObject;

/** 食事の通知の裏方: 時刻が来たら通知を出して次を予約する / 入力欄の1行を記録する / 再起動・時刻の変更・更新のあとに予約を組み直す */
public class KcalReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context c, Intent in) {
        String a = in == null ? null : in.getAction();
        if (a == null) return;
        if (KcalNote.FIRE.equals(a)) {
            JSONObject x = KcalNote.find(c, in.getIntExtra(KcalNote.ID, -1));
            if (x == null) return; // 予約を消したあとに届いた分
            KcalNote.show(c, x, null, true);
            KcalNote.arm(c, x);
        } else if (KcalNote.REPLY.equals(a)) {
            reply(c, in);
        } else {
            KcalNote.arm(c);
        }
    }

    private void reply(Context c, Intent in) {
        int id = in.getIntExtra(KcalNote.ID, -1);
        Bundle b = RemoteInput.getResultsFromIntent(in);
        CharSequence s = b == null ? null : b.getCharSequence(KcalNote.INPUT);
        String text = s == null ? "" : s.toString().trim();
        boolean ok = false;
        try {
            ok = text.length() > 0 && QuickKcal.add(c, new JSONObject().put("text", text));
        } catch (JSONException e) {
            // 文字だけなので起きない
        }
        JSONObject x = KcalNote.find(c, id);
        if (x == null) {
            x = new JSONObject();
            try {
                x.put(KcalNote.ID, id).put("title", c.getString(R.string.widget_food));
            } catch (JSONException e) {
                return;
            }
        }
        // 出し直さないと、入力欄が「送信中」のまま残る
        KcalNote.show(c, x, ok ? c.getString(R.string.kcal_done) + ": " + text : c.getString(R.string.kcal_bad), false);
    }
}
