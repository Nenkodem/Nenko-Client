package pl.nenko.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Bindy z kilkoma klawiszami (np. Left Control + B). Minecraft zna tylko jeden klawisz na bind, wiec ostatni
 * z kombinacji jest zwyklym bindem, a pozostale trzymamy tutaj i sprawdzamy, czy sa wcisniete.
 */
public final class KeyCombos {
    /** Nazwa bindu -> wszystkie klawisze kombinacji; ostatni to klawisz zapisany w samym bindzie. */
    private static final Map<String, List<InputConstants.Key>> COMBOS = new HashMap<>();

    private KeyCombos() {
    }

    public static void set(KeyMapping mapping, List<InputConstants.Key> keys) {
        if (keys.size() > 1) {
            COMBOS.put(mapping.getName(), List.copyOf(keys));
        } else {
            COMBOS.remove(mapping.getName());
        }
    }

    /** Kombinacja bindu albo null (tez gdy klawisz zmieniono poza nasza kombinacja, np. w Controls). */
    private static List<InputConstants.Key> of(KeyMapping mapping) {
        List<InputConstants.Key> keys = COMBOS.get(mapping.getName());
        return keys != null && keys.get(keys.size() - 1).getName().equals(mapping.saveString()) ? keys : null;
    }

    /** Czy wszystkie klawisze poza ostatnim sa teraz wcisniete (zwykly bind: zawsze tak). */
    public static boolean held(KeyMapping mapping) {
        if (COMBOS.isEmpty()) {
            return true;
        }
        List<InputConstants.Key> keys = of(mapping);
        if (keys != null) {
            for (int i = 0; i < keys.size() - 1; i++) {
                if (!down(keys.get(i))) {
                    return false;
                }
            }
        }
        return true;
    }

    public static String label(KeyMapping mapping) {
        List<InputConstants.Key> keys = of(mapping);
        return keys == null ? mapping.getTranslatedKeyMessage().getString() : join(keys);
    }

    private static String join(List<InputConstants.Key> keys) {
        StringBuilder text = new StringBuilder();
        for (InputConstants.Key key : keys) {
            text.append(text.length() == 0 ? "" : " + ").append(key.getDisplayName().getString());
        }
        return text.toString();
    }

    private static boolean down(InputConstants.Key key) {
        if (key.getValue() < 0) {
            return false;
        }
        long handle = Compat.windowHandle(Minecraft.getInstance().getWindow());
        if (key.getType() == InputConstants.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(handle, key.getValue()) == GLFW.GLFW_PRESS;
        }
        return key.getType() == InputConstants.Type.KEYSYM && GLFW.glfwGetKey(handle, key.getValue()) == GLFW.GLFW_PRESS;
    }

    /** Zapis do configu (null = zwykly bind). */
    static String save(KeyMapping mapping) {
        List<InputConstants.Key> keys = of(mapping);
        if (keys == null) {
            return null;
        }
        StringBuilder text = new StringBuilder();
        for (InputConstants.Key key : keys) {
            text.append(text.length() == 0 ? "" : ",").append(key.getName());
        }
        return text.toString();
    }

    static void load(KeyMapping mapping, String value) {
        List<InputConstants.Key> keys = new ArrayList<>();
        if (value != null) {
            try {
                for (String name : value.split(",")) {
                    keys.add(InputConstants.getKey(name));
                }
            } catch (Exception ignored) {
                keys.clear();
            }
        }
        set(mapping, keys);
    }

    /** Ustawianie bindu: zbiera wciskane klawisze, dopoki wszystkie nie zostana puszczone. */
    public static final class Capture {
        private final List<InputConstants.Key> keys = new ArrayList<>();

        public void reset() {
            keys.clear();
        }

        public void add(InputConstants.Key key) {
            if (!keys.contains(key)) {
                keys.add(key);
            }
        }

        public boolean isEmpty() {
            return keys.isEmpty();
        }

        /** Cos wcisnieto i wszystko juz puszczono. */
        public boolean done() {
            return !keys.isEmpty() && keys.stream().noneMatch(KeyCombos::down);
        }

        /** Ustawia bind na zebrane klawisze. */
        public void apply(KeyMapping mapping) {
            mapping.setKey(keys.get(keys.size() - 1));
            set(mapping, keys);
        }

        public String text() {
            return join(keys) + " + ...";
        }
    }
}
