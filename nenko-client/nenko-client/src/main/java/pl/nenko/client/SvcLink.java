package pl.nenko.client;

/**
 * Odczyt stanu klienta Simple Voice Chat (przez refleksje, bez zaleznosci w buildzie): czy ma wyciszony albo
 * wylaczony mikrofon. Gdy SVC jest wybrany jako mikrofon rozmow, jego bind/przycisk wyciszenia dziala tez u nas.
 * Przy kazdym bledzie (brak SVC, inna wersja) zwraca false, czyli nic nie wycisza.
 */
public final class SvcLink {
    private static final String CLIENT_MANAGER = "de.maxhenkel.voicechat.voice.client.ClientManager";

    private static long checkedAt;
    private static boolean cached;

    private SvcLink() {
    }

    /**
     * True, gdy SVC nie nadaje: ma wyciszony/wylaczony mikrofon albo (bez naszego push-to-talk) czeka na swoj klawisz
     * push-to-talk. Odswiezane co ~200 ms.
     */
    public static boolean micOff() {
        long now = System.currentTimeMillis();
        if (now - checkedAt < 60) {
            return cached;
        }
        checkedAt = now;
        cached = false;
        if (!ClientSettings.MIC_SVC.equals(ClientSettings.micDevice) || !ClientSettings.svcInstalled()) {
            return false;
        }
        try {
            Class<?> manager = Class.forName(CLIENT_MANAGER);
            Object states = manager.getMethod("getPlayerStateManager").invoke(null);
            if (states != null) {
                boolean muted = Boolean.TRUE.equals(states.getClass().getMethod("isMuted").invoke(states));
                boolean disabled = Boolean.TRUE.equals(states.getClass().getMethod("isDisabled").invoke(states));
                cached = muted || disabled;
            }
            if (!cached && !ClientSettings.pushToTalk) {
                // SVC w trybie "naciskaj, zeby mowic" (jego klawisz) albo wlasne wykrywanie glosu: nadajemy tylko wtedy, gdy SVC nadaje
                Object client = manager.getMethod("getClient").invoke(null);
                Object mic = client == null ? null : client.getClass().getMethod("getMicThread").invoke(client);
                if (mic != null) {
                    cached = Boolean.FALSE.equals(mic.getClass().getMethod("shouldTransmitAudio").invoke(mic));
                }
            }
        } catch (Throwable ignored) {
            // SVC inny niz oczekiwany - nie wyciszamy
        }
        return cached;
    }

    private static boolean active() {
        return ClientSettings.MIC_SVC.equals(ClientSettings.micDevice) && ClientSettings.svcInstalled();
    }

    private static Object states() throws Exception {
        Class<?> manager = Class.forName(CLIENT_MANAGER);
        return manager.getMethod("getPlayerStateManager").invoke(null);
    }

    /** Czy SVC jest wybrany jako mikrofon i da sie nim sterowac. */
    public static boolean linked() {
        if (!active()) {
            return false;
        }
        try {
            return states() != null;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Wyciszony mikrofon w SVC (false, gdy SVC niedostepny). */
    public static boolean muted() {
        return flag("isMuted");
    }

    /** "Wylaczony" SVC (czyli u nas: wyciszona rozmowa). */
    public static boolean disabled() {
        return flag("isDisabled");
    }

    public static void setMuted(boolean v) {
        set("setMuted", v);
    }

    public static void setDisabled(boolean v) {
        set("setDisabled", v);
    }

    private static boolean flag(String getter) {
        if (!active()) {
            return false;
        }
        try {
            Object s = states();
            return s != null && Boolean.TRUE.equals(s.getClass().getMethod(getter).invoke(s));
        } catch (Throwable t) {
            return false;
        }
    }

    private static void set(String setter, boolean v) {
        if (!active()) {
            return;
        }
        try {
            Object s = states();
            if (s != null) {
                s.getClass().getMethod(setter, boolean.class).invoke(s, v);
            }
        } catch (Throwable ignored) {
            // inna wersja SVC - bez synchronizacji
        }
        checkedAt = 0;
    }
}
