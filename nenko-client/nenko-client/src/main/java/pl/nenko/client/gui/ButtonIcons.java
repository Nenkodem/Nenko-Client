package pl.nenko.client.gui;

import net.minecraft.network.chat.Component;
import pl.nenko.client.Lang;

import java.util.HashMap;
import java.util.Map;

/**
 * Mala ikonka przed napisem na przyciskach z tekstem. Dobierana po napisie, wiec przyciski nie musza jej podawac;
 * napisy, ktorych tu nie ma (wartosci ustawien, klawisze, symbole), zostaja bez ikonki.
 */
final class ButtonIcons {
    /** {klucz Minecrafta, ikonka} */
    private static final String[][] VANILLA = {
            {"menu.singleplayer", "btn_person"}, {"menu.multiplayer", "btn_people"}, {"menu.options", "gear"},
            {"menu.quit", "btn_power"}, {"menu.returnToGame", "play"}, {"gui.advancements", "btn_trophy"},
            {"gui.stats", "btn_stats"}, {"menu.shareToLan", "btn_globe"}, {"menu.returnToMenu", "btn_exit"},
            {"menu.disconnect", "btn_exit"}};

    /** {napis angielski, ikonka} - porownywany tez z tlumaczeniem z Lang.t. */
    private static final String[][] TEXT = {
            {"Wardrobe", "btn_shirt"}, {"Mods", "btn_puzzle"}, {"Cosmetics", "btn_shirt"}, {"Skin", "btn_face"},
            {"Shop", "btn_cart"}, {"Equip", "btn_check"}, {"Unequip", "close"}, {"Not for sale yet", "lock"},
            {"Open folder", "btn_folder"}, {"Arms: classic", "btn_person"}, {"Arms: slim", "btn_person"},
            {"Use this skin", "btn_check"}, {"Reset", "undo"}, {"Editor", "brush"}, {"Edit", "brush"},
            {"Locked", "lock"}, {"Confirm?", "btn_check"}, {"Delete", "trash"}, {"Delete all", "trash"},
            {"Back", "btn_back"}, {"Close", "close"}, {"Cancel", "close"}, {"Choose icon", "btn_image"},
            {"Style", "style"}, {"Styles", "style"}, {"Waypoints", "btn_pin"}, {"Done", "btn_check"},
            {"Here", "btn_pin"}, {"Letter", "btn_letter"}, {"New", "plus"}, {"Add", "plus"},
            {"Use for new waypoints", "btn_check"}, {"Apply to waypoint", "btn_check"}, {"Applied!", "btn_check"},
            {"Clear", "eraser"}, {"Import", "btn_download"}, {"Send", "btn_send"}, {"Undo", "undo"},
            {"Save", "save"}, {"Copy", "copy"}, {"Enable", "btn_check"}, {"Remove", "trash"}};

    /** {klucz Lang.tr, napis zapasowy albo null, ikonka} */
    private static final String[][] KEYS = {
            {"ui.back", null, "btn_back"}, {"ui.done", null, "btn_check"}, {"replay.save", "Save", "save"},
            {"replay.discard", "Discard", "trash"}, {"replay.play", "Play", "play"},
            {"replay.folder", "Open folder", "btn_folder"}, {"friends.add", "Add", "plus"},
            {"friends.remove", "Remove", "trash"}, {"profile.activate", "Activate", "btn_check"},
            {"profile.delete", "Delete", "trash"}, {"profile.create", "New profile", "plus"}};

    private static final Map<String, String> CACHE = new HashMap<>();

    private ButtonIcons() {
    }

    /** Napis bez "+ " na poczatku (zastepuje go ikonka plusa) i bez wielokropka na koncu ("Options..."). */
    static String strip(String label) {
        String name = label.startsWith("+ ") ? label.substring(2) : label;
        if (name.endsWith("...")) {
            return name.substring(0, name.length() - 3);
        }
        return name.endsWith("\u2026") ? name.substring(0, name.length() - 1) : name;
    }

    /** Nazwa ikonki uicon_* dla napisu przycisku albo null. */
    static String of(String label) {
        String name = strip(label);
        // licznik w nawiasie, np. "Send (2)"
        int count = name.lastIndexOf(" (");
        if (count > 0 && name.endsWith(")")) {
            name = name.substring(0, count);
        }
        if (!CACHE.containsKey(name)) {
            CACHE.put(name, find(name));
        }
        return CACHE.get(name);
    }

    private static String find(String name) {
        for (String[] e : VANILLA) {
            if (strip(Component.translatable(e[0]).getString()).equals(name)) {
                return e[1];
            }
        }
        for (String[] e : TEXT) {
            if (e[0].equals(name) || Lang.t(e[0]).equals(name)) {
                return e[1];
            }
        }
        for (String[] e : KEYS) {
            if ((e[1] == null ? Lang.tr(e[0]) : Lang.tr(e[0], e[1])).equals(name)) {
                return e[2];
            }
        }
        return null;
    }
}
