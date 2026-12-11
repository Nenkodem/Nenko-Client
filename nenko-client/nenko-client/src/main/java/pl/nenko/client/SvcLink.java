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
}
