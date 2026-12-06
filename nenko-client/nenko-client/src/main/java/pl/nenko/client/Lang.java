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
        map(Language.ES, "es", "esan", "gl", "ast", "ca", "eu", "val", "nah");
        map(Language.RU, "ru", "be", "kk", "ky", "tg", "tt", "ba", "cv", "os", "ce", "kv", "sah");
        map(Language.DE, "de", "bar", "ksh", "nds", "lb", "fra", "sxu");
        map(Language.FR, "fr", "br", "oc");
        map(Language.IT, "it", "vec", "lmo", "fur");
        map(Language.ZH, "zh", "lzh");
        map(Language.HI, "hi");
        map(Language.AR, "ar");
        map(Language.BN, "bn");
        map(Language.PT, "pt");
        map(Language.ID, "id", "ms", "zlm");
        map(Language.JA, "ja");
        map(Language.TR, "tr", "az");
        map(Language.UK, "uk", "ry");
        map(Language.RO, "ro");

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
        add("module.nametag",
                "Own Nametag", "Własny nametag", "Nombre propio",
                "Свой ник", "Eigener Name", "Mon pseudo",
                "Nome personale", "自己的名牌", "अपना नेमटैग",
                "اسمي", "আমার নেমট্যাগ", "Meu nome",
                "Nama sendiri", "自分の名札", "Kendi isim etiketi",
                "Власний нік", "Nume propriu");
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
                "Gold saturation outline", "Złota obwódka nasycenia", "Contorno dorado de saturación",
                "Золотой контур насыщения", "Goldener Sättigungsrahmen", "Contour doré de saturation",
                "Contorno dorato saturazione", "金色饱和度轮廓", "सुनहरा संतृप्ति आउटलाइन",
                "إطار ذهبي للإشباع", "সোনালি পরিতৃপ্তি আউটলাইন", "Contorno dourado de saciedade",
                "Garis emas saturasi", "金色の満腹度枠", "Altın doygunluk çerçevesi",
                "Золотий контур насичення", "Contur auriu saturație");
        add("setting.held",
                "Held food preview", "Podgląd trzymanego jedzenia", "Vista previa de la comida en mano",
                "Предпросмотр еды в руке", "Vorschau für Essen in der Hand", "Aperçu de la nourriture en main",
                "Anteprima del cibo in mano", "手持食物预览", "हाथ में खाने का पूर्वावलोकन",
                "معاينة الطعام في اليد", "হাতে থাকা খাবারের প্রিভিউ", "Pré-visualização da comida na mão",
                "Pratinjau makanan di tangan", "手持ち食料のプレビュー", "Eldeki yiyecek önizlemesi",
                "Попередній перегляд їжі в руці", "Previzualizare mâncare în mână");
        add("setting.tooltip",
                "Tooltip: hunger + saturation", "Podpowiedź: głód + nasycenie", "Descripción: hambre + saturación",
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
        return BY_BASE.getOrDefault(base, Language.EN);
    }

    public static Language getOverride() {
        return override;
    }

    public static void setOverride(Language language) {
        override = language;
    }

    /** Aktualny jezyk klienta (nadaza za zmiana jezyka w Minecrafcie). */
    public static Language current() {
        if (override != null) {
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
            return fallback;
        }
        int index = current().ordinal();
        String value = index < row.length ? row[index] : null;
        return value == null || value.isEmpty() ? row[0] : value;
    }

    public static String tr(String key) {
        return tr(key, key);
    }
}
