package pl.nenko.client.gui;

import pl.nenko.client.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import pl.nenko.client.ClientSettings;

import java.lang.reflect.Method;
import java.util.List;

/**
 * Wlasna czcionka interfejsu Nenko (Poppins, jak na logo). W ustawieniach mozna wrocic do czcionki Minecrafta.
 * Styl z czcionka jest budowany refleksja, bo Style.withFont ma inny argument w roznych wersjach Minecrafta;
 * gdy sie nie uda, uzywana jest zwykla czcionka.
 */
public final class NenkoFont {
    private static Style style;
    private static boolean built;

    private NenkoFont() {
    }

    private static Style style() {
        if (!built) {
            built = true;
            try {
                Identifier id = Identifier.fromNamespaceAndPath("nenkoclient", "nenko");
                // W grze nazwy metod sa zamienione (intermediary), wiec metode withFont rozpoznajemy po typie argumentu.
                for (Method m : Style.class.getMethods()) {
                    if (m.getParameterCount() != 1 || m.getReturnType() != Style.class
                            || java.lang.reflect.Modifier.isStatic(m.getModifiers())) {
                        continue;
                    }
                    Class<?> p = m.getParameterTypes()[0];
                    Object arg = null;
                    if (p == Identifier.class) {
                        arg = id;
                    } else if (!p.isPrimitive() && p != Boolean.class && p != Integer.class && p != String.class) {
                        for (Class<?> n : p.getDeclaredClasses()) {
                            if (n.isInterface() || !p.isAssignableFrom(n)) {
                                continue;
                            }
                            for (java.lang.reflect.Constructor<?> k : n.getDeclaredConstructors()) {
                                if (k.getParameterCount() == 1 && k.getParameterTypes()[0] == Identifier.class) {
                                    k.setAccessible(true);
                                    arg = k.newInstance(id);
                                }
                            }
                        }
                    }
                    if (arg != null) {
                        style = (Style) m.invoke(Style.EMPTY, arg);
                        break;
                    }
                }
            } catch (Throwable t) {
                style = null;
            }
        }
        return style;
    }

    /** Tekst w czcionce Nenko (albo zwykly, gdy wylaczona w ustawieniach). */
    public static Component c(String text) {
        Style s = ClientSettings.minecraftFont ? null : style();
        return s == null ? Component.literal(text) : Component.literal(text).withStyle(s);
    }

    public static int width(Font font, String text) {
        return font.width(c(text));
    }

    public static int width(Font font, Component text) {
        return font.width(text);
    }

    public static int width(Font font, FormattedCharSequence text) {
        return font.width(text);
    }

    public static void draw(GuiGraphics g, Font font, String text, int x, int y, int color) {
        g.drawString(font, c(text), x, y, color, ClientSettings.minecraftFont);
    }

    public static void draw(GuiGraphics g, Font font, String text, int x, int y, int color, boolean shadow) {
        g.drawString(font, c(text), x, y, color, shadow);
    }

    public static void draw(GuiGraphics g, Font font, Component text, int x, int y, int color) {
        g.drawString(font, text, x, y, color, ClientSettings.minecraftFont);
    }

    public static void draw(GuiGraphics g, Font font, Component text, int x, int y, int color, boolean shadow) {
        g.drawString(font, text, x, y, color, shadow);
    }

    public static void draw(GuiGraphics g, Font font, FormattedCharSequence text, int x, int y, int color) {
        g.drawString(font, text, x, y, color, ClientSettings.minecraftFont);
    }

    public static void draw(GuiGraphics g, Font font, FormattedCharSequence text, int x, int y, int color,
                            boolean shadow) {
        g.drawString(font, text, x, y, color, shadow);
    }

    /**
     * Rysuje pole tekstowe (bez ramki) czcionka Nenko; pisanie dalej obsluguje EditBox.
     * Z czcionka Minecrafta rysuje sie zwykle pole.
     */
    public static void drawInput(GuiGraphics g, Font font, net.minecraft.client.gui.components.EditBox box,
                                 String hint, int x, int y, int width) {
        drawInput(g, font, box, hint, x, y, width, 0xFFE0E0E0);
    }

    /** Cale pole w stylu Nenko: ramka w miejscu pola i tekst Nenko; pisanie i klikanie obsluguje EditBox. */
    public static void field(GuiGraphics g, Font font, net.minecraft.client.gui.components.EditBox box, String hint) {
        field(g, font, box, hint, 0xFFE0E0E0);
    }

    public static void field(GuiGraphics g, Font font, net.minecraft.client.gui.components.EditBox box, String hint,
                             int textColor) {
        int x = box.getX();
        int y = box.getY();
        int w = box.getWidth();
        int h = box.getHeight();
        Ui.draw9(g, Ui.BTN, x, y, w, h);
        if (box.isFocused()) {
            Ui.draw9(g, Ui.BTN_O, x, y, w, h);
        }
        if (!box.getHighlighted().isEmpty()) {
            g.fill(x + 3, y + 3, x + 5 + Math.min(w - 8, width(font, box.getHighlighted())), y + h - 3, Theme.c(0x663DDC84));
        }
        drawInput(g, font, box, hint, x + 4, y + (h - 8) / 2, w - 8, textColor);
    }

    private static void drawInput(GuiGraphics g, Font font, net.minecraft.client.gui.components.EditBox box,
                                  String hint, int x, int y, int width, int textColor) {
        String value = box.getValue();
        if (value.isEmpty() && !box.isFocused()) {
            draw(g, font, plainSubstrByWidth(font, hint, width), x, y, 0xFF8A8A92);
            return;
        }
        int cursor = Math.max(0, Math.min(box.getCursorPosition(), value.length()));
        // za dlugi tekst przewija sie tak, by kursor byl widoczny
        int start = 0;
        while (start < cursor && width(font, value.substring(start, cursor)) > width - 2) {
            start++;
        }
        String shown = plainSubstrByWidth(font, value.substring(start), width);
        draw(g, font, shown, x, y, textColor);
        if (box.isFocused() && System.currentTimeMillis() / 500 % 2 == 0) {
            int cx = x + width(font, value.substring(start, cursor));
            g.fill(cx, y - 1, cx + 1, y + 9, 0xFFE0E0E0);
        }
    }

    /** Skraca tekst tak, by miescil sie w maxWidth (mierzone czcionka Nenko). */
    public static String plainSubstrByWidth(Font font, String text, int maxWidth) {
        int end = text.length();
        while (end > 0 && width(font, text.substring(0, end)) > maxWidth) {
            end--;
        }
        return text.substring(0, end);
    }

    public static List<FormattedCharSequence> split(Font font, String text, int maxWidth) {
        return font.split(c(text), maxWidth);
    }

    public static List<FormattedCharSequence> split(Font font, Component text, int maxWidth) {
        return font.split(text, maxWidth);
    }
}
