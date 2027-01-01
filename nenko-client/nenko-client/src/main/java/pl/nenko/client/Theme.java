package pl.nenko.client;

import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** Kolory Nenko Client: motyw zielony (domyslny) albo czarny. */
public final class Theme {
    private static final Map<Identifier, Identifier> BLACK_TEXTURES = new HashMap<>();
    /** Obrazki takie same w kazdym motywie: logo, kolo kolorow i przelaczniki. */
    private static final Set<String> KEPT = Set.of("logo.png", "colorwheel.png", "track_on.png", "track_off.png", "knob.png");
    public static boolean black;

    public static int ACCENT = 0xFF2ECC71;
    public static int ACCENT_SOFT = 0xCC2ECC71;
    public static int ACCENT_DARK = 0xFF1E6B40;
    public static int PANEL = 0xAA0B0F0D;
    public static int PANEL_LIGHT = 0xEE1B2420;
    public static int PANEL_HOVER = 0xEE24332C;
    public static int SIDEBAR = 0xE80C120F;
    public static int BG_TOP = 0xE010251A;
    public static int BG_BOTTOM = 0xE0050806;
    public static int OFF = 0xFF55605A;
    public static int TEXT = 0xFFFFFFFF;
    public static int MUTED = 0xFFAAB5AE;

    private Theme() {
    }

    public static void setBlack(boolean value) {
        black = value;
        ACCENT = c(0xFF2ECC71);
        ACCENT_SOFT = c(0xCC2ECC71);
        ACCENT_DARK = c(0xFF1E6B40);
        PANEL = c(0xAA0B0F0D);
        PANEL_LIGHT = c(0xEE1B2420);
        PANEL_HOVER = c(0xEE24332C);
        SIDEBAR = c(0xE80C120F);
        BG_TOP = c(0xE010251A);
        BG_BOTTOM = c(0xE0050806);
        OFF = c(0xFF55605A);
        TEXT = c(0xFFFFFFFF);
        MUTED = c(0xFFAAB5AE);
    }

    /** Kolor w wybranym motywie: w czarnym ciemne tla sa czarne, jasne zielenie biale, posrednie ciemnoszare. */
    public static int c(int argb) {
        if (!black) {
            return argb;
        }
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        int l = Math.round(0.2126f * r + 0.7152f * g + 0.0722f * b);
        if (Math.max(r, Math.max(g, b)) < 72) {
            l = l / 4;
        } else if (g > r + 3 && g > b + 2) {
            l = l >= 105 ? 235 : 66;
        } else {
            return argb;
        }
        return (argb & 0xFF000000) | l * 0x010101;
    }

    /** Obrazek interfejsu w wybranym motywie (czarne wersje leza w textures/gui/black). */
    public static Identifier tex(Identifier id) {
        if (!black || !id.getNamespace().equals(NenkoClient.MOD_ID) || !id.getPath().startsWith("textures/gui/")
                || KEPT.contains(id.getPath().substring("textures/gui/".length()))) {
            return id;
        }
        return BLACK_TEXTURES.computeIfAbsent(id, k -> Identifier.fromNamespaceAndPath(NenkoClient.MOD_ID,
                "textures/gui/black/" + k.getPath().substring("textures/gui/".length())));
    }
}
