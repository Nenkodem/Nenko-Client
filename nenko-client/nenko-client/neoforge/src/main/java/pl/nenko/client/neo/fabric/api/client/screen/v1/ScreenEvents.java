package pl.nenko.client.neo.fabric.api.client.screen.v1;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import pl.nenko.client.neo.Event;

/** Jak w Fabric API: rejestracje dla ekranu znikaja przy jego ponownym init. */
public final class ScreenEvents {
    public interface AfterInit {
        void afterInit(Minecraft client, Screen screen, int width, int height);
    }

    public interface AfterRender {
        void afterRender(Screen screen, GuiGraphics graphics, int mouseX, int mouseY, float delta);
    }

    public interface Remove {
        void onRemove(Screen screen);
    }

    public static final Event<AfterInit> AFTER_INIT = new Event<>();
    private static final Map<Screen, Event<AfterRender>> RENDER = new IdentityHashMap<>();
    private static final Map<Screen, Event<Remove>> REMOVE = new IdentityHashMap<>();

    public static Event<AfterRender> afterRender(Screen screen) {
        return RENDER.computeIfAbsent(screen, s -> new Event<>());
    }

    /** Nazwa z Fabric API dla 26.x. */
    public static Event<AfterRender> afterExtract(Screen screen) {
        return afterRender(screen);
    }

    public static Event<Remove> remove(Screen screen) {
        return REMOVE.computeIfAbsent(screen, s -> new Event<>());
    }

    public static void beforeInit(Screen screen) {
        RENDER.remove(screen);
        REMOVE.remove(screen);
    }

    public static void fireRender(Screen screen, GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        Event<AfterRender> event = RENDER.get(screen);
        if (event != null) {
            for (AfterRender r : event.listeners()) {
                r.afterRender(screen, graphics, mouseX, mouseY, delta);
            }
        }
    }

    public static void fireRemove(Screen screen) {
        Event<Remove> event = REMOVE.remove(screen);
        RENDER.remove(screen);
        if (event != null) {
            for (Remove r : event.listeners()) {
                r.onRemove(screen);
            }
        }
    }
}
