package com.terraformersmc.modmenu.api;

import net.minecraft.client.gui.screens.Screen;

/** Tylko do kompilacji (nie trafia do jara). */
@FunctionalInterface
public interface ConfigScreenFactory<S extends Screen> {
    S create(Screen parent);
}
