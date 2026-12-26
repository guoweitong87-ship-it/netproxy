package com.feiyu.netproxy;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/** Home-screen widget: two one-tap switches backed by the native control core. */
public class WhaleWidgetProvider extends AppWidgetProvider {
    private static final String ACTION_PROXY = "com.feiyu.netproxy.widget.PROXY";
    private static final String ACTION_GAME = "com.feiyu.netproxy.widget.GAME";

    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_feiyu);
        views.setTextViewText(R.id.widgetTitle, I18n.t(context, "鲸鱼代理"));
        views.setTextViewText(R.id.widgetSub, I18n.t(context, "点一下切换，长按拖动可调整"));
        views.setTextViewText(R.id.widgetProxy, I18n.t(context, "代理 开/关"));
        views.setTextViewText(R.id.widgetGame, I18n.t(context, "游戏模式 开/关"));
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        Intent proxy = new Intent(context, WhaleWidgetProvider.class).setAction(ACTION_PROXY);
        Intent game = new Intent(context, WhaleWidgetProvider.class).setAction(ACTION_GAME);
        views.setOnClickPendingIntent(R.id.widgetProxy, PendingIntent.getBroadcast(context, 1, proxy, flags));
        views.setOnClickPendingIntent(R.id.widgetGame, PendingIntent.getBroadcast(context, 2, game, flags));
        for (int id : ids) manager.updateAppWidget(id, views);
    }

    @Override public void onReceive(final Context context, Intent intent) {
        super.onReceive(context, intent);
        final String action = intent.getAction();
        if (!ACTION_PROXY.equals(action) && !ACTION_GAME.equals(action)) return;
        final Context app = context.getApplicationContext();
        new Thread(new Runnable() {
            @Override public void run() {
                NetProxyCore core = new NetProxyCore();
                try {
                    NetProxyCore.State s = core.readState();
                    if (ACTION_PROXY.equals(action)) {
                        boolean on = "ready".equals(s.serviceState) || "starting".equals(s.serviceState) || "preparing".equals(s.serviceState);
                        core.setProxyEnabled(!on);
                    } else {
                        core.setGameMode(!s.gameModeActive);
                    }
                } catch (Exception ignored) {}
            }
        }).start();
    }
}
