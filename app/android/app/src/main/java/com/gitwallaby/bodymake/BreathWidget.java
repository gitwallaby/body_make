package com.gitwallaby.bodymake;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/** ホーム画面の『ブレスワーク』。押すとアプリのブレスワークの画面を開くだけ(記録や数字は持たない)。 */
public class BreathWidget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_breath);
            views.setOnClickPendingIntent(R.id.widget_breath_root, open(context, "mind"));
            manager.updateAppWidget(id, views);
        }
    }

    private static PendingIntent open(Context context, String view) {
        Intent i = new Intent(context, MainActivity.class);
        i.setAction("com.gitwallaby.bodymake.OPEN");
        i.putExtra(BmOpenPlugin.EXTRA, view);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(context, 1, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
