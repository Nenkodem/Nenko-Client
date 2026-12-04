package pl.nenko.client;

import net.minecraft.client.Minecraft;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Jezyki klienta: angielski (domyslny), polski, hiszpanski i rosyjski.
 * Jezyk wybiera sie sam na podstawie jezyka ustawionego w Minecrafcie:
 * - polski -> polski,
 * - hiszpanskie warianty (es_*) oraz jezyki regionalne Hiszpanii (galicyjski, asturyjski, katalonski,
 *   baskijski), bo ich uzytkownicy znaja hiszpanski -> hiszpanski,
 * - rosyjski oraz jezyki, w ktorych rosyjski jest powszechnym drugim jezykiem (bialoruski, kazachski,
 *   kirgiski, tadzycki, tatarski, baszkirski, czuwaski, osetyjski, czeczenski, komi, jakucki) -> rosyjski,
 * - cala reszta, takze portugalski (w Portugalii i Brazylii ludzie znaja raczej angielski niz hiszpanski)
 *   oraz ukrainski, bulgarski, serbski, macedonski i mongolski (tam mlodsi gracze znaja raczej angielski) -> angielski.
 * Brakujacy klucz zawsze wraca do angielskiego tekstu.
 */
public final class Lang {
    public enum Language { EN, PL, ES, RU }

    private static final Set<String> SPANISH = Set.of("es", "gl", "ast", "ca", "eu");
    private static final Set<String> RUSSIAN = Set.of("ru", "be", "kk", "ky", "tg", "tt", "ba", "cv", "os", "ce",
            "kv", "sah");

    private static final Map<String, String[]> TEXT = new HashMap<>();
    private static String lastCode = "";
    private static Language cached = Language.EN;

    private Lang() {
    }

    /** Dodaje tlumaczenie: kolejnosc to angielski, polski, hiszpanski, rosyjski. */
    private static void add(String key, String en, String pl, String es, String ru) {
        TEXT.put(key, new String[] {en, pl, es, ru});
    }

    static {
        // nazwy funkcji
        add("module.fps", "FPS", "FPS", "FPS", "FPS");
        add("module.cps", "CPS", "CPS", "CPS", "CPS");
        add("module.ping", "Ping", "Ping", "Ping", "Пинг");
        add("module.keystrokes", "Keystrokes", "Klawisze", "Teclas", "Клавиши");
        add("module.zoom", "Zoom", "Zoom", "Zoom", "Зум");
        add("module.fullbright", "Fullbright", "Pełna jasność", "Brillo máximo", "Полная яркость");
        add("module.tnt", "TNT", "TNT", "TNT", "TNT");
        add("module.freelook", "Freelook", "Wolna kamera", "Cámara libre", "Свободный обзор");
        add("module.saturation", "Saturation", "Nasycenie", "Saturación", "Насыщение");
        add("module.nametag", "Own Nametag", "Własny nametag", "Nombre propio", "Свой ник");
        add("module.combo", "Combo", "Combo", "Combo", "Комбо");
        add("module.armor", "Armor HUD", "HUD zbroi", "HUD de armadura", "HUD брони");

        // ustawienia
        add("setting.key", "Key", "Klawisz", "Tecla", "Клавиша");
        add("setting.toggle", "Toggle mode", "Tryb przełączania", "Modo alternar", "Режим переключения");
        add("setting.invert", "Invert Y", "Odwróć oś Y", "Invertir eje Y", "Инвертировать ось Y");
        add("setting.bg", "Background", "Tło", "Fondo", "Фон");
        add("setting.bgcolor", "Background color", "Kolor tła", "Color de fondo", "Цвет фона");
        add("setting.textcolor", "Text color", "Kolor tekstu", "Color del texto", "Цвет текста");
        add("setting.pressed", "Pressed color", "Kolor wciśniętego", "Color al pulsar", "Цвет нажатия");
        add("setting.bars", "Durability bars", "Paski wytrzymałości", "Barras de durabilidad", "Полоски прочности");
        add("setting.hideempty", "Hide when no armor", "Ukryj bez zbroi", "Ocultar sin armadura",
                "Скрывать без брони");
        add("setting.bar", "Gold saturation outline", "Złota obwódka nasycenia", "Contorno dorado de saturación",
                "Золотой контур насыщения");
        add("setting.held", "Held food preview", "Podgląd trzymanego jedzenia", "Vista previa de la comida en mano",
                "Предпросмотр еды в руке");
        add("setting.tooltip", "Tooltip: hunger + saturation", "Podpowiedź: głód + nasycenie",
                "Descripción: hambre + saturación", "Подсказка: голод + насыщение");

        // menu i edytor
        add("ui.enabled", "Enabled", "Włączone", "Activado", "Включено");
        add("ui.back", "Back", "Wstecz", "Atrás", "Назад");
        add("ui.presskey", "Press a key...", "Naciśnij klawisz...", "Pulsa una tecla...", "Нажмите клавишу...");
        add("ui.edithud", "Edit HUD", "Edytuj HUD", "Editar HUD", "Изменить HUD");
        add("ui.tab.all", "All", "Wszystkie", "Todo", "Все");
        add("ui.tab.hud", "HUD", "HUD", "HUD", "HUD");
        add("ui.tab.tools", "Tools", "Narzędzia", "Herramientas", "Инструменты");
        add("ui.done", "Done", "Gotowe", "Hecho", "Готово");
        add("ui.editor.title", "HUD editor", "Edytor HUD", "Editor de HUD", "Редактор HUD");
        add("ui.editor.select", "Click an element to select it", "Kliknij element, aby go wybrać",
                "Haz clic en un elemento para seleccionarlo", "Нажмите на элемент, чтобы выбрать его");
        add("ui.editor.hint",
                "Drag to move  -  drag a corner to resize  -  Backspace or the X button to turn off",
                "Przeciągnij, aby przesunąć  -  przeciągnij róg, aby zmienić rozmiar  -  Backspace lub przycisk X wyłącza",
                "Arrastra para mover  -  arrastra una esquina para cambiar el tamaño  -  Retroceso o el botón X lo desactiva",
                "Перетащите, чтобы переместить  -  потяните за угол, чтобы изменить размер  -  Backspace или кнопка X отключает");

        // napisy na HUD
        add("hud.combo", "Combo", "Combo", "Combo", "Комбо");
        add("hud.ms", "ms", "ms", "ms", "мс");
        add("hud.lmb", "LMB", "LPM", "IZQ", "ЛКМ");
        add("hud.rmb", "RMB", "PPM", "DER", "ПКМ");
        add("hud.space", "SPACE", "SPACJA", "ESPACIO", "ПРОБЕЛ");
    }

    /** Wybiera jezyk klienta na podstawie kodu jezyka Minecrafta, np. "pl_pl", "pt_br", "uk_ua". */
    public static Language fromMinecraftCode(String code) {
        String lower = code == null ? "" : code.toLowerCase(Locale.ROOT);
        int cut = lower.indexOf('_');
        String base = cut < 0 ? lower : lower.substring(0, cut);
        if (base.equals("pl")) {
            return Language.PL;
        }
        if (SPANISH.contains(base)) {
            return Language.ES;
        }
        if (RUSSIAN.contains(base)) {
            return Language.RU;
        }
        return Language.EN;
    }

    /** Aktualny jezyk klienta (nadaza za zmiana jezyka w Minecrafcie). */
    public static Language current() {
        Minecraft mc = Minecraft.getInstance();
        String code = mc == null || mc.getLanguageManager() == null ? "" : mc.getLanguageManager().getSelected();
        if (code != null && !code.equals(lastCode)) {
            lastCode = code;
            cached = fromMinecraftCode(code);
        }
        return cached;
    }

    /** Tekst dla klucza w aktualnym jezyku; gdy go nie ma, zwraca podany tekst zapasowy (angielski). */
    public static String tr(String key, String fallback) {
        String[] row = TEXT.get(key);
        if (row == null) {
            return fallback;
        }
        String value = row[current().ordinal()];
        return value == null || value.isEmpty() ? row[0] : value;
    }

    public static String tr(String key) {
        return tr(key, key);
    }
}
