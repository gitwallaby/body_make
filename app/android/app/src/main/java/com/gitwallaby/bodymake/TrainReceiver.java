package com.gitwallaby.bodymake;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 計画のリマインドの裏方: 時刻が来たら通知を出す / 『これから』『途中』『達成』を記録する / 再起動・時刻の変更・更新のあとに予約を組み直す */
public class TrainReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context c, Intent in) {
        String a = in == null ? null : in.getAction();
        if (a == null) return;
        if (TrainNote.FIRE.equals(a)) {
            TrainNote.fired(c, in.getIntExtra(TrainNote.ID, -1));
        } else if (TrainNote.MARK.equals(a)) {
            String date = in.getStringExtra(TrainNote.DATE);
            String st = in.getStringExtra(TrainNote.ST);
            if (date != null && st != null) TrainNote.marked(c, date, st);
        } else {
            TrainNote.arm(c);
            PlanWidget.refresh(c);
        }
    }
}
