package com.rido.music;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.RemoteViews;

/**
 * Widget layar utama Rido Music: judul lagu + putar/jeda + berikutnya.
 * Keadaan dibaca dari SharedPreferences yang ditulis PlayerService
 * tiap lagu atau keadaan putar berubah.
 */
public class RidoWidgetProvider extends AppWidgetProvider {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent != null && AppWidgetManager.ACTION_APPWIDGET_UPDATE
                .equals(intent.getAction())) {
            AppWidgetManager manager = AppWidgetManager.getInstance(context);
            int[] ids = manager.getAppWidgetIds(
                    new ComponentName(context, RidoWidgetProvider.class));
            if (ids != null && ids.length > 0) onUpdate(context, manager, ids);
            return;
        }
        super.onReceive(context, intent);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager,
                         int[] appWidgetIds) {
        SharedPreferences sp = context.getSharedPreferences(
                "rido_music", Context.MODE_PRIVATE);
        String title = sp.getString("widget_title", "Rido Music");
        String artist = sp.getString("widget_artist", "Ketuk buat buka");
        boolean playing = sp.getBoolean("widget_playing", false);
        for (int id : appWidgetIds) {
            RemoteViews views = new RemoteViews(
                    context.getPackageName(), R.layout.widget_rido_music);
            views.setTextViewText(R.id.widget_title, title);
            views.setTextViewText(R.id.widget_artist, artist);
            views.setImageViewResource(R.id.widget_toggle, playing
                    ? android.R.drawable.ic_media_pause
                    : android.R.drawable.ic_media_play);

            Intent open = new Intent(context, MainActivity.class);
            open.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP
                    | Intent.FLAG_ACTIVITY_NEW_TASK);
            views.setOnClickPendingIntent(R.id.widget_root,
                    PendingIntent.getActivity(context, 10, open,
                            PendingIntent.FLAG_UPDATE_CURRENT
                                    | PendingIntent.FLAG_IMMUTABLE));
            views.setOnClickPendingIntent(R.id.widget_toggle,
                    serviceIntent(context, PlayerService.ACTION_TOGGLE, 11));
            views.setOnClickPendingIntent(R.id.widget_next,
                    serviceIntent(context, PlayerService.ACTION_NEXT, 12));
            manager.updateAppWidget(id, views);
        }
    }

    private PendingIntent serviceIntent(Context context, String action,
                                        int requestCode) {
        Intent intent = new Intent(context, PlayerService.class);
        intent.setAction(action);
        return PendingIntent.getService(context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT
                        | PendingIntent.FLAG_IMMUTABLE);
    }
}
