package pl.nenko.client.neo.fabric.api.client.rendering.v1.hud;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

public final class HudElementRegistry {
    public interface HudElement {
        void render(GuiGraphics graphics, DeltaTracker delta);
    }

    public record Attached(Identifier before, HudElement element) {
    }

    public static final List<Attached> ELEMENTS = new ArrayList<>();

    public static void attachElementBefore(Identifier before, Identifier id, HudElement element) {
        ELEMENTS.add(new Attached(before, element));
    }
}
