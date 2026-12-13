package pl.nenko.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

import pl.nenko.client.gui.Ui;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Wlasne ikony: gotowe, wygladzone obrazki (assets/nenkoclient/textures/gui/icon_*.png),
 * w wersji zielonej (wlaczona) i szarej (wylaczona). Male wersje sa do HUD, duze do menu.
 */
public final class Icons {
    /** Domyslny rozmiar ikony na HUD (w jednostkach GUI). */
    public static final int SIZE = 12;

    private static final int BIG = 128;
    private static final int SMALL = 96;
    private static final List<String> IDS = List.of("fps", "cps", "ping", "keystrokes", "zoom",
            "fullbright", "tnt", "freelook", "saturation", "nametag", "combo", "armor", "borderless", "effects", "chat", "settings", "waypoints", "replay", "crosshair", "containers");
    private static final Map<String, Identifier> CACHE = new HashMap<>();

    private Icons() {
    }

    private static Identifier tex(String id, String variant) {
        return CACHE.computeIfAbsent("icon_" + id + "_" + variant, name ->
                Identifier.fromNamespaceAndPath(NenkoClient.MOD_ID, "textures/gui/" + name + ".png"));
    }

    private static Identifier uiTex(String id) {
        return CACHE.computeIfAbsent("uicon_" + id, name ->
                Identifier.fromNamespaceAndPath(NenkoClient.MOD_ID, "textures/gui/" + name + ".png"));
    }

    /** Biala ikona interfejsu (plus, oko, kosz, klodka, paleta, zebatka) w dowolnym kolorze ARGB. */
    public static void drawUi(GuiGraphics graphics, String id, int x, int y, int size, int color) {
        Ui.blitTinted(graphics, uiTex(id), x, y, size, size, 96, color);
    }

    /**
     * Rysuje ikone modulu o podanym id w kwadracie o boku size (jednostki GUI).
     * color = Theme.OFF daje szara ikone, kazdy inny kolor zielona.
     */
    public static void draw(GuiGraphics graphics, String id, int x, int y, int size, int color) {
        if (id.equals("containers")) {
            // prawdziwy item Shulker Box z gry zamiast wlasnej ikony
            graphics.pose().pushMatrix();
            graphics.pose().translate((float) x, (float) y);
            graphics.pose().scale(size / 16f, size / 16f);
            graphics.renderItem(net.minecraft.world.item.Items.SHULKER_BOX.getDefaultInstance(), 0, 0);
            graphics.pose().popMatrix();
            return;
        }
        if (!IDS.contains(id)) {
            return;
        }
        boolean small = size <= 16 && color != Theme.OFF;
        String variant = small ? "s" : (color == Theme.OFF ? "o" : "a");
        int tex = small ? SMALL : BIG;
        graphics.blit(RenderPipelines.GUI_TEXTURED, tex(id, variant), x, y, 0f, 0f, size, size, tex, tex, tex, tex);
    }
}
