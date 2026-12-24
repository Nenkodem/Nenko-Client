package pl.nenko.client.gui;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Tlo menu Nenko: od 1.20.5 gra sama rysuje panorame pod kazdym ekranem (starsze wersje maja wlasny plik). */
public abstract class NenkoBackdropScreen extends Screen {
    protected NenkoBackdropScreen(Component title) {
        super(title);
    }
}
