package pl.nenko.client.neo;

import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import pl.nenko.client.neo.fabric.api.client.screen.v1.ScreenEvents;

/** 26.4: mysz i czas klatki sa juz w samym obiekcie rysujacym. */
final class NeoScreenRender {
    static void register() {
        NeoForge.EVENT_BUS.addListener(ScreenEvent.Render.Post.class,
                e -> ScreenEvents.fireRender(e.getScreen(), e.getGuiGraphics()));
    }
}
