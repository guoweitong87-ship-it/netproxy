package com.feiyu.netproxy;

import android.os.Handler;
import android.os.Looper;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/** Quick Settings tile: toggle the NetProxy service without opening the app. */
public class ProxyTileService extends TileService {
    private final NetProxyCore core = new NetProxyCore();

    @Override public void onStartListening() {
        super.onStartListening();
        refreshTile();
    }

    @Override public void onTileAdded() {
        super.onTileAdded();
        refreshTile();
    }

    @Override public void onClick() {
        super.onClick();
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    NetProxyCore.State s = core.readState();
                    boolean on = "ready".equals(s.serviceState) || "starting".equals(s.serviceState) || "preparing".equals(s.serviceState);
                    core.setProxyEnabled(!on);
                } catch (Exception ignored) {}
                refreshTile();
            }
        }).start();
    }

    private void refreshTile() {
        new Thread(new Runnable() {
            @Override public void run() {
                final NetProxyCore.State s = core.readState();
                final boolean on = "ready".equals(s.serviceState) || "starting".equals(s.serviceState) || "preparing".equals(s.serviceState);
                new Handler(Looper.getMainLooper()).post(new Runnable() {
                    @Override public void run() {
                        Tile t = getQsTile();
                        if (t == null) return;
                        t.setState(on ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
                        t.setLabel(on ? I18n.t(ProxyTileService.this, "代理已开") : I18n.t(ProxyTileService.this, "代理已关"));
                        t.updateTile();
                    }
                });
            }
        }).start();
    }
}
