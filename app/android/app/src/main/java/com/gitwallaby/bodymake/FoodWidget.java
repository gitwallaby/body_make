package com.gitwallaby.bodymake;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/** ホーム画面の『食事記録』。押すと 食品・数値・単位・成分 の小さな窓(KcalActivity)が出る。アプリ本体は開かない。 */
public class FoodWidget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        Intent i = new Intent(context, KcalActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pi = PendingIntent.getActivity(context, 3, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        for (int id : ids) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_food);
            views.setOnClickPendingIntent(R.id.widget_food_root, pi);
            manager.updateAppWidget(id, views);
        }
    }
}
