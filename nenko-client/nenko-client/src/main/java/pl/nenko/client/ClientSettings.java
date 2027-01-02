package pl.nenko.client;

import net.fabricmc.loader.api.FabricLoader;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.Mixer;
import javax.sound.sampled.TargetDataLine;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/** Ogolne ustawienia klienta (nie naleza do zadnej funkcji). Zapisuja sie w tym samym configu. */
public final class ClientSettings {
    /** Animacja wjazdu kafelkow po otwarciu menu. */
    public static boolean menuAnimations = true;

    /** Funkcje online (logo nad nickiem innych graczy z clientem, znajomi): wysylaja Twoj nick do serwera Nenko. */
    public static final boolean onlineFeatures = true;

    /** Mikrofon rozmow: "" = domyslny systemowy, SVC = mikrofon z Simple Voice Chat, inaczej nazwa urzadzenia. */
    public static final String MIC_SVC = "@svc";
    public static String micDevice = "";

    /** Push-to-talk w rozmowach: mikrofon nadaje tylko gdy trzymasz klawisz (zamiast wykrywania glosu). */
    public static boolean pushToTalk;
    /** Nie przeszkadzac: przychodzace polaczenia nie pokazuja okienka ani dzwieku (widac je tylko w menu znajomych). */
    public static boolean dnd;

    /** Dynamiczne FPS: gdy okno jest nieaktywne albo zminimalizowane, gra ogranicza FPS do podanych wartosci. */
    /** Limity odleglosci: nie rysuje bardzo dalekich itemow, ramek, skrzynek, tabliczek itp. (domyslnie wylaczone). */
    public static boolean distanceLimits;
    /** Jeden wariant tekstury na blok (bez losowego obracania np. trawy). */
    public static boolean noTextureRotation;
    /** Zamiast ekranu ladowania zasobow w swiecie: maly pasek w rogu. */
    public static boolean backgroundLoading;
    /** Bez powiadomien i licznika zaproszen do znajomych (same zaproszenia zostaja w zakladce Add friend). */
    public static boolean hideFriendRequests;
    /** Id paczek zasobow ustawionych nad paczka serwera (po jednym w linii). */
    public static String packsAboveServer = "";
    /** Zamiast wpisu na czacie po zrzucie ekranu: miniatura w rogu z edytorem i wysylaniem znajomym. */
    public static boolean screenshotManager = true;
    /** Pelny ekran jako okno bez ramki (wersje przed 26.3; nowsze maja to wbudowane). */
    public static boolean borderless = true;
    /** Podglad serwera (ikona, MOTD, ping) pod polem adresu w Direct Connection. */
    public static boolean serverPreview = true;
    /** Wlasne menu glowne Nenko (true) albo zwykle menu Minecrafta (false). */
    public static boolean nenkoMenu = true;
    /** Wlasne menu pauzy Nenko (true) albo zwykle pauza Minecrafta (false). */
    public static boolean nenkoPause = true;
    /** Czy zalozona jest peleryna Nenko (kosmetyki). */
    public static boolean capeOn;
    /** Miejsca na kole emotek (nazwa z Emotes.Emote albo "" = puste), od gory zgodnie z zegarem. */
    public static final String[] emoteSlots = {"WAVE", "DANCE", "BREAKDANCE", "BACKFLIP", "PUSHUPS", "HELICOPTER",
            "FLOSS", "ZOMBIE"};
    /** Czy uzywac czcionki Minecrafta zamiast wlasnej czcionki interfejsu Nenko. */
    public static boolean minecraftFont;
    /** Czarny motyw interfejsu zamiast zielonego. */
    public static boolean blackTheme;
    /** Ustawienia tej instalacji (gry i klienta) przejmuje kazda nowa instalacja z Nenko Client. */
    public static boolean shareSettings;
    public static boolean dynamicFps;
    public static int dynFpsInactive = 15;
    public static int dynFpsMinimized = 5;

    /** Tlumienie szumow mikrofonu w rozmowach (RNNoise). */
    public static boolean noiseSuppression = true;

    /** Czy otwarte menu Nenko zatrzymuje gre jednoosobowa. */
    public static boolean pauseInMenus = true;

    private static final AudioFormat MIC_FORMAT = new AudioFormat(16000f, 16, 1, true, false);

    private ClientSettings() {
    }

    public static boolean svcInstalled() {
        return FabricLoader.getInstance().isModLoaded("voicechat");
    }

    /** Nazwy wszystkich urzadzen, z ktorych mozna nagrywac dzwiek. */
    public static List<String> micDevices() {
        List<String> out = new ArrayList<>();
        DataLine.Info info = new DataLine.Info(TargetDataLine.class, MIC_FORMAT);
        try {
            for (Mixer.Info mi : AudioSystem.getMixerInfo()) {
                if (mi.getName().startsWith("Port ")) {
                    continue;
                }
                try {
                    if (AudioSystem.getMixer(mi).isLineSupported(info) && !out.contains(mi.getName())) {
                        out.add(mi.getName());
                    }
                } catch (Exception ignored) {
                    // urzadzenie niedostepne
                }
            }
        } catch (Throwable ignored) {
            // brak systemu dzwieku
        }
        return out;
    }

    /** Wszystkie wybieralne opcje: Auto, (Simple Voice Chat), urzadzenia. */
    public static List<String> micChoices() {
        List<String> all = new ArrayList<>();
        all.add("");
        if (svcInstalled()) {
            all.add(MIC_SVC);
        }
        all.addAll(micDevices());
        return all;
    }

    public static String micLabel() {
        return micLabel(micDevice);
    }

    public static String micLabel(String choice) {
        if (choice.isEmpty()) {
            return Lang.t("System default microphone");
        }
        if (MIC_SVC.equals(choice)) {
            return Lang.t("Simple Voice Chat microphone");
        }
        return choice;
    }

    /** Nazwa mikrofonu ustawiona w Simple Voice Chat (pusta = domyslny), albo null gdy brak moda / pliku. */
    private static String svcMicName() {
        if (!svcInstalled()) {
            return null;
        }
        Path file = FabricLoader.getInstance().getConfigDir().resolve("voicechat").resolve("voicechat-client.properties");
        if (!Files.exists(file)) {
            return null;
        }
        try (InputStream in = Files.newInputStream(file)) {
            Properties props = new Properties();
            props.load(in);
            String name = props.getProperty("microphone", "").trim();
            return name.isEmpty() ? null : name;
        } catch (Exception e) {
            return null;
        }
    }

    /** Otwiera wybrany mikrofon; gdy go nie ma albo sie nie da - domyslny systemowy. */
    public static TargetDataLine openMic() throws Exception {
        DataLine.Info info = new DataLine.Info(TargetDataLine.class, MIC_FORMAT);
        String wanted = MIC_SVC.equals(micDevice) ? svcMicName() : micDevice;
        if (wanted != null && !wanted.isEmpty()) {
            for (Mixer.Info mi : AudioSystem.getMixerInfo()) {
                if (mi.getName().equals(wanted)) {
                    try {
                        return (TargetDataLine) AudioSystem.getMixer(mi).getLine(info);
                    } catch (Exception ignored) {
                        break; // wracamy do domyslnego
                    }
                }
            }
        }
        return (TargetDataLine) AudioSystem.getLine(info);
    }
}
