package com.terraformersmc.modmenu.api;

/** Tylko do kompilacji (nie trafia do jara): prawdziwe API dostarcza Mod Menu w grze. */
public interface ModMenuApi {
    default ConfigScreenFactory<?> getModConfigScreenFactory() {
        return screen -> null;
    }
}
