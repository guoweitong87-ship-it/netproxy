package com.feiyu.netproxy;

import android.os.Handler;
import android.os.Looper;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/** Quick Settings tile: toggle game mode without opening the app. */
public class GameModeTileService extends TileService {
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
                    core.setGameMode(!s.gameModeActive);
                } catch (Exception ignored) {}
                refreshTile();
            }
        }).start();
    }

    private void refreshTile() {
        new Thread(new Runnable() {
            @Override public void run() {
                final NetProxyCore.State s = core.readState();
                new Handler(Looper.getMainLooper()).post(new Runnable() {
                    @Override public void run() {
                        Tile t = getQsTile();
                        if (t == null) return;
                        t.setState(s.gameModeActive ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
                        t.setLabel(s.gameModeActive ? I18n.t(GameModeTileService.this, "游戏模式开") : I18n.t(GameModeTileService.this, "游戏模式关"));
                        t.updateTile();
                    }
                });
            }
        }).start();
    }
}
