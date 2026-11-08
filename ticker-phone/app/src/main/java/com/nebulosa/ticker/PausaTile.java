package com.nebulosa.ticker;

import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/** Mosaico de ajustes rápidos para pausar o reanudar el ticker sin abrir la app. */
public class PausaTile extends TileService {
    @Override
    public void onStartListening() {
        actualizar();
    }

    @Override
    public void onClick() {
        Ajustes a = new Ajustes(this);
        a.pausa(!a.pausa());
        actualizar();
    }

    private void actualizar() {
        Tile t = getQsTile();
        if (t == null) {
            return;
        }
        Ajustes a = new Ajustes(this);
        boolean encendido = a.activo() && !a.pausa();
        t.setState(encendido ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        t.setLabel(getString(R.string.tile_pausa));
        t.updateTile();
    }
}
