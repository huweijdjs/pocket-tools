package com.pocketlab.examcompass;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import java.time.LocalDate;
import java.util.List;

public class CompassWidget extends AppWidgetProvider {
    static final String PREF = "compass";
    static final String KEY = "items";

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        for (int id : appWidgetIds) updateOne(context, manager, id);
    }

    static void updateOne(Context context, AppWidgetManager manager, int id) {
        RemoteViews v = new RemoteViews(context.getPackageName(), R.layout.widget_compass);
        List<CountdownCore.Item> items = CountdownCore.split(
                context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY, ""));
        List<CountdownCore.Item> up = CountdownCore.upcoming(items, LocalDate.now(), 3);
        StringBuilder sb = new StringBuilder();
        if (up.isEmpty()) {
            sb.append("还没有倒计时\n点开添加考试、报名或体检节点");
        } else {
            for (int i = 0; i < up.size(); i++) {
                CountdownCore.Item it = up.get(i);
                long d = CountdownCore.daysBetween(LocalDate.now(), it);
                if (i > 0) sb.append('\n');
                sb.append(it.title).append(" · ").append(CountdownCore.label(d));
                if (it.hasTime()) sb.append(String.format(java.util.Locale.US, " %02d:%02d", it.hour, it.minute));
            }
        }
        v.setTextViewText(R.id.widget_body, sb.toString());
        Intent open = new Intent(context, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.widget_root, pi);
        manager.updateAppWidget(id, v);
    }

    public static void refreshAll(Context context) {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(context);
            int[] ids = m.getAppWidgetIds(new ComponentName(context, CompassWidget.class));
            for (int id : ids) updateOne(context, m, id);
        } catch (Exception ignored) {
        }
    }
}
