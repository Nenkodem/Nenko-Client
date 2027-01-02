package pl.nenko.client;

import net.minecraft.client.Minecraft;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Jezyki klienta: angielski (domyslny), polski, hiszpanski, rosyjski, niemiecki, francuski, wloski,
 * chinski (uproszczony), hindi, arabski, bengalski, portugalski, indonezyjski, japonski, turecki,
 * ukrainski i rumunski.
 * Jezyk wybiera sie sam na podstawie jezyka ustawionego w Minecrafcie. Odmiany i jezyki pokrewne trafiaja
 * do jednego z nich (np. chinski tradycyjny -> uproszczony, austriacki niemiecki -> niemiecki, malajski ->
 * indonezyjski, jezyki regionalne Hiszpanii -> hiszpanski). Jezyki, ktorych nie obslugujemy, dostaja
 * angielski - tam, gdzie ludzie znaja go zwykle lepiej niz ktorykolwiek z naszych jezykow
 * (np. koreanski, wietnamski, dunski, holenderski).
 * Brakujacy klucz zawsze wraca do angielskiego tekstu.
 */
public final class Lang {
    /** Kolejnosc musi byc taka sama jak kolejnosc tlumaczen w add(...). */
    public enum Language { EN, PL, ES, RU, DE, FR, IT, ZH, HI, AR, BN, PT, ID, JA, TR, UK, RO }

    private static final Map<String, Language> BY_BASE = new HashMap<>();
    private static final Map<String, String[]> TEXT = new HashMap<>();
    /** Polskie teksty dla angielskich napisow wpisanych w kodzie (klucz = angielski tekst). */
    private static final Map<String, String> PL_BY_EN = Map.ofEntries(
            Map.entry("Call timed out", "Upłynął czas połączenia"),
            Map.entry("Call connection lost", "Utracono połączenie rozmowy"),
            Map.entry("is FaceTiming you", "dzwoni do ciebie przez FaceTime"),
            Map.entry("is calling you", "dzwoni do ciebie"),
            Map.entry("Busy", "Zajęty"),
            Map.entry("Friend is offline (needs Nenko Client)", "Znajomy jest offline (wymaga Nenko Client)"),
            Map.entry("Daily limit: picture only, without voice.", "Dzienny limit: sam obraz, bez głosu."),
            Map.entry("Video is limited right now (server load). Voice still works.", "Wideo jest teraz ograniczone (obciążenie serwera). Głos nadal działa."),
            Map.entry("Calls are paused for today (server limit reached). Try again later.", "Rozmowy są dziś wstrzymane (limit serwera). Spróbuj później."),
            Map.entry("Wait a moment before calling again", "Poczekaj chwilę przed ponownym dzwonieniem"),
            Map.entry("Call ended", "Rozmowa zakończona"),
            Map.entry("Calls unavailable (Online features off or not connected)", "Rozmowy niedostępne (funkcje online wyłączone lub brak połączenia)"),
            Map.entry("Microphone not available", "Mikrofon niedostępny"),
            Map.entry("declined the call", "odrzucił rozmowę"),
            Map.entry("is offline", "jest offline"),
            Map.entry("Waiting for video...", "Czekam na wideo..."),
            Map.entry("FaceTime...", "FaceTime..."),
            Map.entry("Voice call...", "Rozmowa głosowa..."),
            Map.entry("Calling...", "Dzwonienie..."),
            Map.entry("Theme", "Motyw"),
            Map.entry("New Nenko Client installations on this computer will use the game and client settings from this version.", "Nowe instalacje Nenko Client na tym komputerze przejmą ustawienia gry i klienta z tej wersji."),
            Map.entry("Settings sync: on", "Synchronizacja ustawień: włączona"),
            Map.entry("Settings sync: off", "Synchronizacja ustawień: wyłączona"),
            Map.entry("Settings sync", "Synchronizacja ustawień"),
            Map.entry("Saturation color", "Kolor saturacji"),
            Map.entry("Language", "Język"),
            Map.entry("Menu key", "Klawisz menu"),
            Map.entry("Friends key", "Klawisz znajomych"),
            Map.entry("Menu animation", "Animacja menu"),
            Map.entry("Call microphone", "Mikrofon rozmów"),
            Map.entry("Noise suppression", "Tłumienie szumów"),
            Map.entry("Pause singleplayer in menus", "Pauza w menu (singleplayer)"),
            Map.entry("Slot boxes", "Okienka"),
            Map.entry("Push to talk", "Naciśnij, aby mówić"),
            Map.entry("Push-to-talk key", "Klawisz „naciśnij, aby mówić”"),
            Map.entry("Do not disturb", "Nie przeszkadzać"),
            Map.entry("Friends", "Znajomi"),
            Map.entry("Hide friend requests", "Nie pokazuj zaproszeń do znajomych"),
            Map.entry("General", "Ogólne"),
            Map.entry("Container Tooltip", "Podgląd kontenerów"),
            Map.entry("Always show", "Zawsze pokazuj"),
            Map.entry("Layout", "Układ"),
            Map.entry("Original", "Oryginalny"),
            Map.entry("Merged", "Zsumowany"),
            Map.entry("Lock with a key", "Blokada klawiszem"),
            Map.entry("Hold Shift to preview", "Przytrzymaj Shift, aby zobaczyć zawartość"),
            Map.entry("Lock key", "Klawisz blokady"),
            Map.entry("Toggle mode", "Tryb przełączania"),
            Map.entry("No loading screen", "No loading screen"),
            Map.entry("Warning: while enabled, Replay can cost FPS even when you are not recording. If you rarely use it, turn it off for smoother gameplay.", "Uwaga: włączony Replay może zabierać FPS, nawet gdy nie nagrywasz. Jeśli rzadko go używasz, dla płynniejszej gry lepiej go wyłączyć."),
            Map.entry("Loading resources", "Wczytywanie zasobów"),
            Map.entry("No texture rotation", "Bez obracania tekstur"),
            Map.entry("Distance limits", "Limity odległości"),
            Map.entry("Screenshot manager", "Menedżer zrzutów"),
            Map.entry("Borderless fullscreen", "Pełny ekran bez ramki"),
            Map.entry("Screenshot saved", "Zapisano zrzut"),
            Map.entry("Screenshots", "Zrzuty ekranu"),
            Map.entry("Mods", "Mody"),
            Map.entry("Minecraft menu", "Menu Minecraft"),
            Map.entry("Nenko menu", "Menu Nenko"),
            Map.entry("Gallery", "Galeria"),
            Map.entry("Replays", "Replaye"),
            Map.entry("Minecraft font in menus", "Czcionka Minecrafta w menu"),
            Map.entry("Server preview in Direct Connection", "Podgląd serwera w „Połącz od razu”"),
            Map.entry("Pinging...", "Łączenie..."),
            Map.entry("Can't connect to server", "Nie można połączyć z serwerem"),
            Map.entry("Disabled by server", "Wyłączone przez serwer"),
            Map.entry("Disabled on this server", "Wyłączone na tym serwerze"),
            Map.entry("Icon before nickname", "Ikona przed nickiem"),
            Map.entry("Nickname...", "Nick..."),
            Map.entry("No screenshots yet", "Brak zrzutów"),
            Map.entry("Click in a menu to edit", "Kliknij w menu, aby edytować"),
            Map.entry("Brush", "Pędzel"),
            Map.entry("Eraser", "Gumka"),
            Map.entry("Undo", "Cofnij"),
            Map.entry("Clear", "Wyczyść"),
            Map.entry("Save", "Zapisz"),
            Map.entry("Send", "Wyślij"),
            Map.entry("Send to friends", "Wyślij znajomym"),
            Map.entry("Select all", "Zaznacz wszystkich"),
            Map.entry("No friends yet", "Brak znajomych"),
            Map.entry("Could not save", "Nie udało się zapisać"),
            Map.entry("Saved", "Zapisano"),
            Map.entry("Sending...", "Wysyłanie..."),
            Map.entry("Sent", "Wysłano"),
            Map.entry("Copy", "Kopiuj"),
            Map.entry("Copied to clipboard", "Skopiowano do schowka"),
            Map.entry("Copy failed on this system", "Kopiowanie nie działa na tym systemie"),
            Map.entry("Rounded slots", "Zaokrąglone sloty"),
            Map.entry("Shulker colours", "Kolory shulkerów"),
            Map.entry("Performance", "Wydajność"),
            Map.entry("Dynamic FPS", "Dynamiczne FPS"),
            Map.entry("FPS when window is inactive", "FPS gdy okno jest nieaktywne"),
            Map.entry("FPS when minimized", "FPS gdy okno zminimalizowane"),
            Map.entry("Enable", "Włącz"),
            Map.entry("Emotes", "Emotki"),
            Map.entry("Emote wheel key", "Klawisz koła emotek"),
            Map.entry("Wave", "Machanie"),
            Map.entry("Dance", "Taniec"),
            Map.entry("Breakdance", "Breakdance"),
            Map.entry("Backflip", "Salto"),
            Map.entry("Push-ups", "Pompki"),
            Map.entry("Helicopter", "Helikopter"),
            Map.entry("Floss", "Floss"),
            Map.entry("Zombie", "Zombie"),
            Map.entry("Confetti", "Konfetti"),
            Map.entry("Hearts", "Serduszka"),
            Map.entry("Air guitar", "Gitara"),
            Map.entry("Player heads", "Główki graczy"),
            Map.entry("System default microphone", "Domyślny mikrofon systemu"),
            Map.entry("Simple Voice Chat microphone", "Mikrofon Simple Voice Chat"),
            Map.entry("Voice call", "Rozmowa głosowa"),
            Map.entry("FaceTime", "FaceTime"),
            Map.entry("Remove friend", "Usuń znajomego"),
            Map.entry("is online", "jest online"),
            Map.entry("sent you a message", "wysłał ci wiadomość"),
            Map.entry("sent an image", "wysłał zdjęcie"),
            Map.entry("sent you a friend request", "wysłał ci zaproszenie do znajomych"),
            Map.entry("Remove friend?", "Usunąć znajomego?"),
            Map.entry("will be removed from your friends.", "zostanie usunięty ze znajomych."),
            Map.entry("Remove", "Usuń"),
            Map.entry("Delete profile?", "Usunąć profil?"),
            Map.entry("will be deleted.", "zostanie usunięty."),
            Map.entry("Delete", "Usuń"),
            Map.entry("Leave the world to watch a replay", "Opuść świat, aby obejrzeć powtórkę"),
            Map.entry("Replay recording started", "Rozpoczęto nagrywanie powtórki"),
            Map.entry("Replay recording paused", "Wstrzymano nagrywanie powtórki"),
            Map.entry("Replay recording resumed", "Wznowiono nagrywanie powtórki"),
            Map.entry("Replay recording deleted", "Usunięto nagranie powtórki"),
            Map.entry("Replay: saving failed", "Powtórka: zapis nie powiódł się"),
            Map.entry("Replay: not recording (join a server with the module on)", "Powtórka: brak nagrywania (wejdź na serwer z włączonym modułem)"),
            Map.entry("Clip saved: ", "Zapisano klip: "),
            Map.entry("Replay: cannot read this file", "Powtórka: nie można odczytać pliku"),
            Map.entry("Replay: recorded on another game version", "Powtórka: nagrana na innej wersji gry"),
            Map.entry("Replay: failed to start", "Powtórka: nie udało się uruchomić"),
            Map.entry("Replay stopped: error", "Powtórka zatrzymana: błąd"),
            Map.entry("Replay starts recording on your next server join", "Powtórka zacznie nagrywać po następnym wejściu na serwer"),
            Map.entry("No Xaero's Minimap waypoints found", "Nie znaleziono punktów Xaero's Minimap"),
            Map.entry("Resume recording", "Wznów nagrywanie"),
            Map.entry("Pause recording", "Wstrzymaj nagrywanie"),
            Map.entry("PAUSED ", "PAUZA "),
            Map.entry("Delete recording?", "Usunąć nagranie?"),
            Map.entry("Saving replay", "Zapisywanie powtórki"),
            Map.entry("Replay starts on your next server join", "Powtórka zacznie nagrywać po następnym wejściu na serwer"),
            Map.entry("Start recording", "Zacznij nagrywać"),
            Map.entry("Finish recording", "Zakończ nagrywanie"),
            Map.entry("Delete recording", "Usuń nagranie"),
            Map.entry("The recording will be permanently deleted.", "Nagranie zostanie trwale usunięte."),
            Map.entry("Cancel", "Anuluj"),
            Map.entry("Esc - close", "Esc - zamknij"),
            Map.entry("Search chat...", "Szukaj na czacie..."),
            Map.entry("Border", "Obramówka"),
            Map.entry("Border color", "Kolor obramówki"),
            Map.entry("Dynamic width", "Dynamiczna szerokość"),
            Map.entry("Orientation", "Ułożenie"),
            Map.entry("Horizontal", "Poziomo"),
            Map.entry("Vertical", "Pionowo"),
            Map.entry("Show durability", "Pokaż wytrzymałość"),
            Map.entry("Color by durability", "Kolor zależny od wytrzymałości"),
            Map.entry("Color by ping", "Kolor zależny od pingu"),
            Map.entry("Show ping in player list", "Pokaż ping na liście graczy (Tab)"),
            Map.entry("Reconnect", "Połącz ponownie"),
            Map.entry("Enable Replay?", "Włączyć Replay?"),
            Map.entry("Replay must be on before you join. Reconnect now?", "Replay musi być włączony przed wejściem. Połączyć ponownie?"),
            Map.entry("Cosmetics", "Kosmetyki"),
            Map.entry("You don't have any cosmetics yet.", "Nie masz jeszcze żadnych kosmetyków."),
            Map.entry("Nenko Cape", "Peleryna Nenko"),
            Map.entry("Equipped", "Założona"),
            Map.entry("Not equipped", "Niezałożona"),
            Map.entry("Unequip", "Zdejmij"),
            Map.entry("Equip", "Załóż"),
            Map.entry("Shop", "Sklep"),
            Map.entry("Wardrobe", "Garderoba"),
            Map.entry("Skin", "Skin"),
            Map.entry("Open folder", "Otwórz folder"),
            Map.entry("Use this skin", "Ustaw ten skin"),
            Map.entry("Arms: slim", "Ręce: cienkie"),
            Map.entry("Arms: classic", "Ręce: klasyczne"),
            Map.entry("Drop a skin PNG file onto this window", "Przeciągnij plik PNG ze skinem na to okno"),
            Map.entry("Uploading...", "Wysyłanie..."),
            Map.entry("Skin changed. Others see it after you rejoin.", "Skin zmieniony. Inni zobaczą go po ponownym wejściu."),
            Map.entry("Too many changes, wait a moment", "Za dużo zmian, poczekaj chwilę"),
            Map.entry("Could not change the skin", "Nie udało się zmienić skina"),
            Map.entry("This is not a 64x64 skin", "To nie jest skin 64x64"),
            Map.entry("Not for sale yet", "Jeszcze nie na sprzedaż"),
            Map.entry("Auto reconnect", "Automatyczne łączenie"),
            Map.entry("Reconnecting in", "Ponowne łączenie za"),
            Map.entry("Auto reconnect stopped", "Automatyczne łączenie zatrzymane"),
            Map.entry("Search...", "Szukaj..."),
            Map.entry("Search items...", "Szukaj przedmiotów..."),
            Map.entry("Brightness", "Jasność"),
            Map.entry("Opacity", "Przezroczystość"),
            Map.entry("Reset", "Resetuj"),
            Map.entry("Settings", "Ustawienia"),
            Map.entry("Add waypoint here", "Dodaj punkt tutaj"),
            Map.entry("Show waypoints", "Pokaż punkty"),
            Map.entry("Hide waypoints", "Ukryj punkty"),
            Map.entry("Hold to delete all", "Przytrzymaj, aby usunąć wszystkie"),
            Map.entry("Editor", "Edytor"),
            Map.entry("Locked", "Zablokowany"),
            Map.entry("Confirm?", "Potwierdzić?"),
            Map.entry("Back", "Wstecz"),
            Map.entry("Close", "Zamknij"),
            Map.entry("Icon", "Ikona"),
            Map.entry("Name", "Nazwa"),
            Map.entry("Distance", "Odległość"),
            Map.entry("Choose icon", "Wybierz ikonę"),
            Map.entry("Style", "Styl"),
            Map.entry("Visible", "Widoczny"),
            Map.entry("Done", "Gotowe"),
            Map.entry("All shown", "Wszystkie widoczne"),
            Map.entry("default", "domyślny"),
            Map.entry("built-in", "wbudowany"),
            Map.entry("default for new", "domyślny dla nowych"),
            Map.entry("Use for new waypoints", "Użyj dla nowych punktów"),
            Map.entry("Applied!", "Zastosowano!"),
            Map.entry("Apply to waypoint", "Zastosuj do punktu"),
            Map.entry("New", "Nowy"),
            Map.entry("Edit", "Edytuj"),
            Map.entry("Built-in style cannot be edited or deleted.", "Wbudowanego stylu nie można edytować ani usunąć."),
            Map.entry("Delete all", "Usuń wszystkie"),
            Map.entry("No waypoints yet.", "Brak punktów."),
            Map.entry("Select a waypoint on the left or add a new one.", "Wybierz punkt po lewej albo dodaj nowy."),
            Map.entry("Show name", "Pokaż nazwę"),
            Map.entry("Here", "Tutaj"),
            Map.entry("Color", "Kolor"),
            Map.entry("Letter", "Litera"),
            Map.entry("No items found.", "Nie znaleziono przedmiotów."),
            Map.entry("Message from Nenko", "Wiadomość od Nenko"),
            Map.entry("Global message sent", "Wysłano wiadomość globalną"),
            Map.entry("Global message: no permission", "Wiadomość globalna: brak uprawnień"),
            Map.entry("Global message failed", "Nie udało się wysłać wiadomości globalnej"),
            Map.entry("Usage: /nenkoglobal <message>", "Użycie: /nenkoglobal <wiadomość>"));

    /** Wlaczone jezyki; reszta tlumaczen zostaje w kodzie na przyszlosc, ale jest wylaczona. */
    public static final java.util.List<Language> ENABLED = java.util.List.of(Language.EN, Language.PL);

    private static String lastCode = "";
    private static Language cached = Language.EN;
    /** Jezyk wybrany recznie w ustawieniach klienta (null = automatycznie wg jezyka Minecrafta). */
    private static Language override = null;

    private Lang() {
    }

    private static void map(Language language, String... bases) {
        for (String base : bases) {
            BY_BASE.put(base, language);
        }
    }

    /** Dodaje tlumaczenie: kolejnosc to EN, PL, ES, RU, DE, FR, IT, ZH, HI, AR, BN, PT, ID, JA, TR, UK, RO. */
    private static void add(String key, String... texts) {
        TEXT.put(key, texts);
    }

    static {
        // przypisanie jezykow Minecrafta (czesc przed "_", np. "pl" z "pl_pl") do jezykow klienta
        map(Language.PL, "pl", "szl");
        // wylaczone na razie: map(Language.ES, "es", "esan", "gl", "ast", "ca", "eu", "val", "nah");
        // wylaczone na razie: map(Language.RU, "ru", "be", "kk", "ky", "tg", "tt", "ba", "cv", "os", "ce", "kv", "sah");
        // wylaczone na razie: map(Language.DE, "de", "bar", "ksh", "nds", "lb", "fra", "sxu");
        // wylaczone na razie: map(Language.FR, "fr", "br", "oc");
        // wylaczone na razie: map(Language.IT, "it", "vec", "lmo", "fur");
        // wylaczone na razie: map(Language.ZH, "zh", "lzh");
        // wylaczone na razie: map(Language.HI, "hi");
        // wylaczone na razie: map(Language.AR, "ar");
        // wylaczone na razie: map(Language.BN, "bn");
        // wylaczone na razie: map(Language.PT, "pt");
        // wylaczone na razie: map(Language.ID, "id", "ms", "zlm");
        // wylaczone na razie: map(Language.JA, "ja");
        // wylaczone na razie: map(Language.TR, "tr", "az");
        // wylaczone na razie: map(Language.UK, "uk", "ry");
        // wylaczone na razie: map(Language.RO, "ro");

        add("module.fps",
                "FPS", "FPS", "FPS",
                "FPS", "FPS", "FPS",
                "FPS", "FPS", "FPS",
                "FPS", "FPS", "FPS",
                "FPS", "FPS", "FPS",
                "FPS", "FPS");
        add("module.cps",
                "CPS", "CPS", "CPS",
                "CPS", "CPS", "CPS",
                "CPS", "CPS", "CPS",
                "CPS", "CPS", "CPS",
                "CPS", "CPS", "CPS",
                "CPS", "CPS");
        add("module.ping",
                "Ping", "Ping", "Ping",
                "Пинг", "Ping", "Ping",
                "Ping", "延迟", "पिंग",
                "بينغ", "পিং", "Ping",
                "Ping", "ピング", "Ping",
                "Пінг", "Ping");
        add("module.keystrokes",
                "Keystrokes", "Klawisze", "Teclas",
                "Клавиши", "Tasten", "Touches",
                "Tasti", "按键", "कुंजियाँ",
                "المفاتيح", "কী", "Teclas",
                "Tombol", "キー入力", "Tuş vuruşları",
                "Клавіші", "Taste");
        add("module.zoom",
                "Zoom", "Zoom", "Zoom",
                "Зум", "Zoom", "Zoom",
                "Zoom", "缩放", "ज़ूम",
                "تكبير", "জুম", "Zoom",
                "Zoom", "ズーム", "Yakınlaştırma",
                "Зум", "Zoom");
        add("module.fullbright",
                "Fullbright", "Pełna jasność", "Brillo máximo",
                "Полная яркость", "Volle Helligkeit", "Luminosité max",
                "Luminosità max", "全亮", "पूरी चमक",
                "سطوع كامل", "পূর্ণ উজ্জ্বলতা", "Brilho máximo",
                "Kecerahan penuh", "明るさ最大", "Tam parlaklık",
                "Повна яскравість", "Luminozitate maximă");
        add("module.tnt",
                "TNT timer", "Licznik TNT", "Temporizador TNT",
                "Таймер TNT", "TNT-Timer", "Minuteur TNT",
                "Timer TNT", "TNT 计时器", "TNT टाइमर",
                "مؤقت TNT", "TNT টাইমার", "Timer de TNT",
                "Timer TNT", "TNTタイマー", "TNT zamanlayıcı",
                "Таймер TNT", "Cronometru TNT");
        add("module.freelook",
                "Freelook", "Wolna kamera", "Cámara libre",
                "Свободный обзор", "Freie Kamera", "Vue libre",
                "Visuale libera", "自由视角", "मुक्त दृश्य",
                "رؤية حرة", "মুক্ত দৃশ্য", "Visão livre",
                "Pandangan bebas", "フリールック", "Serbest bakış",
                "Вільний огляд", "Privire liberă");
        add("module.saturation",
                "Saturation", "Nasycenie", "Saturación",
                "Насыщение", "Sättigung", "Saturation",
                "Saturazione", "饱和度", "संतृप्ति",
                "الإشباع", "পরিতৃপ্তি", "Saciedade",
                "Saturasi", "隠し満腹度", "Doygunluk",
                "Насичення", "Saturație");
        add("module.combo",
                "Combo", "Combo", "Combo",
                "Комбо", "Combo", "Combo",
                "Combo", "连击", "कॉम्बो",
                "كومبو", "কম্বো", "Combo",
                "Kombo", "コンボ", "Kombo",
                "Комбо", "Combo");
        add("module.armor",
                "Armor HUD", "HUD zbroi", "HUD de armadura",
                "HUD брони", "Rüstungsanzeige", "Affichage armure",
                "HUD armatura", "护甲显示", "कवच HUD",
                "عرض الدرع", "বর্ম HUD", "HUD de armadura",
                "Tampilan armor", "防具HUD", "Zırh HUD'ı",
                "HUD броні", "HUD armură");
        add("module.borderless",
                "Borderless Fullscreen", "Pełny ekran bez ramki", "Pantalla completa sin bordes",
                "Полноэкранный режим без рамки", "Randloses Vollbild", "Plein écran sans bordure",
                "Schermo intero senza bordi", "无边框全屏", "बॉर्डरलेस फ़ुलस्क्रीन",
                "ملء الشاشة بلا حدود", "বর্ডারলেস ফুলস্ক্রিন", "Tela cheia sem bordas",
                "Layar penuh tanpa bingkai", "ボーダーレスフルスクリーン", "Çerçevesiz tam ekran",
                "Повноекранний режим без рамки", "Ecran complet fără margini");
        add("setting.key",
                "Key", "Klawisz", "Tecla",
                "Клавиша", "Taste", "Touche",
                "Tasto", "按键", "कुंजी",
                "المفتاح", "কী", "Tecla",
                "Tombol", "キー", "Tuş",
                "Клавіша", "Tastă");
        add("setting.toggle",
                "Toggle mode", "Tryb przełączania", "Modo alternar",
                "Режим переключения", "Umschaltmodus", "Mode bascule",
                "Modalità interruttore", "切换模式", "टॉगल मोड",
                "وضع التبديل", "টগল মোড", "Modo alternar",
                "Mode alihkan", "トグルモード", "Aç/kapat modu",
                "Режим перемикання", "Mod comutare");
        add("setting.invert",
                "Invert Y", "Odwróć oś Y", "Invertir eje Y",
                "Инвертировать ось Y", "Y-Achse invertieren", "Inverser l'axe Y",
                "Inverti asse Y", "反转Y轴", "Y अक्ष उलटें",
                "عكس المحور Y", "Y অক্ষ উল্টান", "Inverter eixo Y",
                "Balik sumbu Y", "Y軸を反転", "Y eksenini ters çevir",
                "Інвертувати вісь Y", "Inversare axa Y");
        add("setting.bg",
                "Background", "Tło", "Fondo",
                "Фон", "Hintergrund", "Arrière-plan",
                "Sfondo", "背景", "पृष्ठभूमि",
                "الخلفية", "পটভূমি", "Fundo",
                "Latar belakang", "背景", "Arka plan",
                "Фон", "Fundal");
        add("setting.bgcolor",
                "Background color", "Kolor tła", "Color de fondo",
                "Цвет фона", "Hintergrundfarbe", "Couleur d'arrière-plan",
                "Colore sfondo", "背景颜色", "पृष्ठभूमि का रंग",
                "لون الخلفية", "পটভূমির রং", "Cor do fundo",
                "Warna latar belakang", "背景色", "Arka plan rengi",
                "Колір фону", "Culoare fundal");
        add("setting.textcolor",
                "Text color", "Kolor tekstu", "Color del texto",
                "Цвет текста", "Textfarbe", "Couleur du texte",
                "Colore testo", "文字颜色", "टेक्स्ट का रंग",
                "لون النص", "লেখার রং", "Cor do texto",
                "Warna teks", "文字色", "Yazı rengi",
                "Колір тексту", "Culoare text");
        add("setting.pressed",
                "Pressed color", "Kolor wciśniętego", "Color al pulsar",
                "Цвет нажатия", "Farbe beim Drücken", "Couleur appuyée",
                "Colore premuto", "按下颜色", "दबाने पर रंग",
                "لون الضغط", "চাপলে রং", "Cor ao pressionar",
                "Warna saat ditekan", "押下時の色", "Basılı renk",
                "Колір натискання", "Culoare la apăsare");
        add("setting.bars",
                "Durability bars", "Paski wytrzymałości", "Barras de durabilidad",
                "Полоски прочности", "Haltbarkeitsbalken", "Barres de durabilité",
                "Barre di durabilità", "耐久条", "टिकाऊपन पट्टियाँ",
                "أشرطة المتانة", "স্থায়িত্ব বার", "Barras de durabilidade",
                "Bilah durabilitas", "耐久バー", "Dayanıklılık çubukları",
                "Смужки міцності", "Bare de durabilitate");
        add("setting.hideempty",
                "Hide when no armor", "Ukryj bez zbroi", "Ocultar sin armadura",
                "Скрывать без брони", "Ohne Rüstung ausblenden", "Masquer sans armure",
                "Nascondi senza armatura", "无护甲时隐藏", "कवच न होने पर छुपाएँ",
                "إخفاء عند عدم وجود درع", "বর্ম না থাকলে লুকান", "Ocultar sem armadura",
                "Sembunyikan tanpa armor", "防具なしで非表示", "Zırh yokken gizle",
                "Ховати без броні", "Ascunde fără armură");
        add("setting.bar",
                "Saturation outline", "Obwódka nasycenia", "Contorno de saturación",
                "Контур насыщения", "Sättigungsrahmen", "Contour de saturation",
                "Contorno saturazione", "饱和度轮廓", "संतृप्ति आउटलाइन",
                "إطار الإشباع", "পরিতৃপ্তি আউটলাইন", "Contorno de saciedade",
                "Garis saturasi", "隠し満腹度の枠", "Doygunluk çerçevesi",
                "Контур насичення", "Contur saturație");
        add("setting.held",
                "Held food preview", "Podgląd trzymanego jedzenia", "Vista previa de la comida en mano",
                "Предпросмотр еды в руке", "Vorschau für Essen in der Hand", "Aperçu de la nourriture en main",
                "Anteprima del cibo in mano", "手持食物预览", "हाथ में खाने का पूर्वावलोकन",
                "معاينة الطعام في اليد", "হাতে থাকা খাবারের প্রিভিউ", "Pré-visualização da comida na mão",
                "Pratinjau makanan di tangan", "手持ち食料のプレビュー", "Eldeki yiyecek önizlemesi",
                "Попередній перегляд їжі в руці", "Previzualizare mâncare în mână");
        add("setting.tooltip",
                "Tooltip", "Podpowiedź", "Descripción: hambre + saturación",
                "Подсказка: голод + насыщение", "Tooltip: Hunger + Sättigung", "Infobulle : faim + saturation",
                "Descrizione: fame + saturazione", "提示: 饥饿值 + 饱和度", "टूलटिप: भूख + संतृप्ति",
                "تلميح: الجوع + الإشباع", "টুলটিপ: ক্ষুধা + পরিতৃপ্তি", "Dica: fome + saciedade",
                "Tooltip: rasa lapar + saturasi", "ツールチップ: 空腹度＋満腹度", "Araç ipucu: açlık + doygunluk",
                "Підказка: голод + насичення", "Descriere: foame + saturație");
        add("ui.enabled",
                "Enabled", "Włączone", "Activado",
                "Включено", "Aktiviert", "Activé",
                "Attivo", "已启用", "सक्षम",
                "مفعّل", "চালু", "Ativado",
                "Aktif", "有効", "Etkin",
                "Увімкнено", "Activat");
        add("ui.back",
                "Back", "Wstecz", "Atrás",
                "Назад", "Zurück", "Retour",
                "Indietro", "返回", "वापस",
                "رجوع", "ফিরে যান", "Voltar",
                "Kembali", "戻る", "Geri",
                "Назад", "Înapoi");
        add("ui.presskey",
                "Press a key...", "Naciśnij klawisz...", "Pulsa una tecla...",
                "Нажмите клавишу...", "Taste drücken...", "Appuyez sur une touche...",
                "Premi un tasto...", "请按下按键...", "कोई कुंजी दबाएँ...",
                "اضغط على مفتاح...", "একটি কী চাপুন...", "Pressione uma tecla...",
                "Tekan sebuah tombol...", "キーを押してください...", "Bir tuşa basın...",
                "Натисніть клавішу...", "Apasă o tastă...");
        add("ui.edithud",
                "Edit HUD", "Edytuj HUD", "Editar HUD",
                "Изменить HUD", "HUD bearbeiten", "Modifier le HUD",
                "Modifica HUD", "编辑HUD", "HUD संपादित करें",
                "تعديل HUD", "HUD সম্পাদনা", "Editar HUD",
                "Ubah HUD", "HUDを編集", "HUD'ı düzenle",
                "Змінити HUD", "Editează HUD");
        add("ui.tab.all",
                "All", "Wszystkie", "Todo",
                "Все", "Alle", "Tout",
                "Tutti", "全部", "सभी",
                "الكل", "সব", "Tudo",
                "Semua", "すべて", "Tümü",
                "Усі", "Toate");
        add("ui.tab.hud",
                "HUD", "HUD", "HUD",
                "HUD", "HUD", "HUD",
                "HUD", "HUD", "HUD",
                "HUD", "HUD", "HUD",
                "HUD", "HUD", "HUD",
                "HUD", "HUD");
        add("ui.tab.tools",
                "Tools", "Narzędzia", "Herramientas",
                "Инструменты", "Werkzeuge", "Outils",
                "Strumenti", "工具", "उपकरण",
                "الأدوات", "টুলস", "Ferramentas",
                "Alat", "ツール", "Araçlar",
                "Інструменти", "Instrumente");
        add("ui.done",
                "Done", "Gotowe", "Hecho",
                "Готово", "Fertig", "Terminé",
                "Fatto", "完成", "हो गया",
                "تم", "সম্পন্ন", "Concluído",
                "Selesai", "完了", "Bitti",
                "Готово", "Gata");
        add("ui.editor.title",
                "HUD editor", "Edytor HUD", "Editor de HUD",
                "Редактор HUD", "HUD-Editor", "Éditeur de HUD",
                "Editor HUD", "HUD编辑器", "HUD संपादक",
                "محرر HUD", "HUD এডিটর", "Editor de HUD",
                "Editor HUD", "HUDエディター", "HUD düzenleyici",
                "Редактор HUD", "Editor HUD");
        add("ui.editor.select",
                "Click an element to select it", "Kliknij element, aby go wybrać", "Haz clic en un elemento para seleccionarlo",
                "Нажмите на элемент, чтобы выбрать его", "Klicke auf ein Element, um es auszuwählen", "Cliquez sur un élément pour le sélectionner",
                "Clicca su un elemento per selezionarlo", "点击元素以选中", "किसी तत्व को चुनने के लिए उस पर क्लिक करें",
                "انقر على عنصر لتحديده", "নির্বাচন করতে একটি উপাদানে ক্লিক করুন", "Clique em um elemento para selecioná-lo",
                "Klik elemen untuk memilihnya", "要素をクリックして選択", "Seçmek için bir öğeye tıklayın",
                "Натисніть на елемент, щоб вибрати його", "Apasă pe un element pentru a-l selecta");
        add("ui.editor.hint",
                "Drag to move  -  drag a corner to resize  -  Backspace or the X button to turn off", "Przeciągnij, aby przesunąć  -  przeciągnij róg, aby zmienić rozmiar  -  Backspace lub przycisk X wyłącza", "Arrastra para mover  -  arrastra una esquina para cambiar el tamaño  -  Retroceso o el botón X lo desactiva",
                "Перетащите, чтобы переместить  -  потяните за угол, чтобы изменить размер  -  Backspace или кнопка X отключает", "Ziehen zum Verschieben  -  Ecke ziehen zum Ändern der Größe  -  Backspace oder X-Button schaltet aus", "Glisser pour déplacer  -  tirer un coin pour redimensionner  -  Retour arrière ou le bouton X désactive",
                "Trascina per spostare  -  trascina un angolo per ridimensionare  -  Backspace o il pulsante X disattiva", "拖动以移动  -  拖动角落以调整大小  -  按 Backspace 或 X 按钮可关闭", "खिसकाने के लिए खींचें  -  आकार बदलने के लिए कोना खींचें  -  Backspace या X बटन से बंद करें",
                "اسحب للتحريك  -  اسحب الزاوية لتغيير الحجم  -  Backspace أو زر X للإيقاف", "সরাতে টানুন  -  আকার বদলাতে কোণা টানুন  -  Backspace বা X বোতাম দিয়ে বন্ধ করুন", "Arraste para mover  -  arraste um canto para redimensionar  -  Backspace ou o botão X desativa",
                "Seret untuk memindahkan  -  seret sudut untuk mengubah ukuran  -  Backspace atau tombol X untuk menonaktifkan", "ドラッグで移動  -  角をドラッグでサイズ変更  -  BackspaceまたはXボタンで無効化", "Taşımak için sürükleyin  -  boyutlandırmak için köşeyi sürükleyin  -  Backspace veya X düğmesi kapatır",
                "Перетягніть, щоб перемістити  -  потягніть за кут, щоб змінити розмір  -  Backspace або кнопка X вимикає", "Trage pentru a muta  -  trage un colț pentru a redimensiona  -  Backspace sau butonul X dezactivează");
        add("hud.combo",
                "Combo", "Combo", "Combo",
                "Комбо", "Combo", "Combo",
                "Combo", "连击", "कॉम्बो",
                "كومبو", "কম্বো", "Combo",
                "Kombo", "コンボ", "Kombo",
                "Комбо", "Combo");
        add("hud.ms",
                "ms", "ms", "ms",
                "мс", "ms", "ms",
                "ms", "毫秒", "मि.से.",
                "مللي ث", "মি.সে.", "ms",
                "ms", "ms", "ms",
                "мс", "ms");
        add("hud.lmb",
                "LMB", "LPM", "IZQ",
                "ЛКМ", "LMT", "CG",
                "SX", "左键", "बायाँ",
                "يسار", "বাম", "ESQ",
                "KIRI", "左", "SOL",
                "ЛКМ", "ST");
        add("hud.rmb",
                "RMB", "PPM", "DER",
                "ПКМ", "RMT", "CD",
                "DX", "右键", "दायाँ",
                "يمين", "ডান", "DIR",
                "KANAN", "右", "SAĞ",
                "ПКМ", "DR");
        add("hud.space",
                "SPACE", "SPACJA", "ESPACIO",
                "ПРОБЕЛ", "LEERTASTE", "ESPACE",
                "SPAZIO", "空格", "स्पेस",
                "مسافة", "স্পেস", "ESPAÇO",
                "SPASI", "スペース", "BOŞLUK",
                "ПРОБІЛ", "SPAȚIU");
    }

    /** Wybiera jezyk klienta na podstawie kodu jezyka Minecrafta, np. "pl_pl", "zh_tw", "de_at". */
    public static Language fromMinecraftCode(String code) {
        String lower = code == null ? "" : code.toLowerCase(Locale.ROOT);
        int cut = lower.indexOf('_');
        String base = cut < 0 ? lower : lower.substring(0, cut);
        Language found = BY_BASE.getOrDefault(base, Language.EN);
        return ENABLED.contains(found) ? found : Language.EN;
    }

    public static Language getOverride() {
        return override != null && ENABLED.contains(override) ? override : null;
    }

    public static void setOverride(Language language) {
        override = language;
    }

    /** Aktualny jezyk klienta (nadaza za zmiana jezyka w Minecrafcie). */
    public static Language current() {
        if (override != null && ENABLED.contains(override)) {
            return override;
        }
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
            return t(fallback);
        }
        int index = current().ordinal();
        String value = index < row.length ? row[index] : null;
        return value == null || value.isEmpty() ? row[0] : value;
    }

    /** Tlumaczy angielski napis wpisany w kodzie (po polsku, gdy wybrany jest polski). */
    public static String t(String en) {
        return current() == Language.PL ? PL_BY_EN.getOrDefault(en, en) : en;
    }

    public static String tr(String key) {
        return tr(key, key);
    }
}
