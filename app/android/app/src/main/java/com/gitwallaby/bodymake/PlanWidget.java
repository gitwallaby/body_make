package com.gitwallaby.bodymake;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.widget.RemoteViews;
import org.json.JSONObject;

/**
 * ホーム画面の『計画』: 今日の計画の名前と、『これから』『途中』『達成』『修正』。最初の3つはアプリを開かずに記録し、『修正』だけアプリのその日の計画を開く。
 * 中身はページが渡した日ごとの計画(TrainNote)。日付が変わったあとは、30分ごとの更新で今日の分になる。
 */
public class PlanWidget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) manager.updateAppWidget(id, views(context));
    }

    static void refresh(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        if (m == null) return;
        int[] ids = m.getAppWidgetIds(new ComponentName(c, PlanWidget.class));
        for (int id : ids) m.updateAppWidget(id, views(c));
    }

    private static RemoteViews views(Context c) {
        String date = TrainNote.today();
        JSONObject d = TrainNote.day(c, date);
        String title = d == null ? "" : d.optString("title");
        String note = d == null ? "" : d.optString("note");
        String st = d == null ? "" : d.optString("st");
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_plan);
        v.setTextViewText(R.id.plan_title, title.length() > 0 ? title : c.getString(R.string.plan_none));
        v.setTextViewText(R.id.plan_note, note.length() > 0 ? note : d == null || title.length() == 0 ? "" : d.optString("body"));
        button(v, R.id.plan_go, TrainNote.GO.equals(st), TrainNote.mark(c, "w", date, TrainNote.GO));
        button(v, R.id.plan_part, TrainNote.PART.equals(st), TrainNote.mark(c, "w", date, TrainNote.PART));
        button(v, R.id.plan_done, TrainNote.DONE.equals(st), TrainNote.mark(c, "w", date, TrainNote.DONE));
        button(v, R.id.plan_fix, false, TrainNote.fix(c, date));
        v.setOnClickPendingIntent(R.id.plan_head, TrainNote.fix(c, date));
        return v;
    }

    /** on = いまの進み(白く塗る) */
    private static void button(RemoteViews v, int id, boolean on, PendingIntent pi) {
        v.setInt(id, "setBackgroundResource", on ? R.drawable.plan_btn_on : R.drawable.plan_btn);
        v.setTextColor(id, on ? 0xFF1A50C4 : 0xFFFFFFFF);
        v.setOnClickPendingIntent(id, pi);
    }
}
