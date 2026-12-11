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

    /** True, gdy w SVC mikrofon jest wyciszony albo wylaczony (odswiezane co ~200 ms). */
    public static boolean micOff() {
        long now = System.currentTimeMillis();
        if (now - checkedAt < 200) {
            return cached;
        }
        checkedAt = now;
        cached = false;
        if (!ClientSettings.MIC_SVC.equals(ClientSettings.micDevice) || !ClientSettings.svcInstalled()) {
            return false;
        }
        try {
            Object states = Class.forName(CLIENT_MANAGER).getMethod("getPlayerStateManager").invoke(null);
            if (states != null) {
                boolean muted = Boolean.TRUE.equals(states.getClass().getMethod("isMuted").invoke(states));
                boolean disabled = Boolean.TRUE.equals(states.getClass().getMethod("isDisabled").invoke(states));
                cached = muted || disabled;
            }
        } catch (Throwable ignored) {
            // SVC inny niz oczekiwany - nie wyciszamy
        }
        return cached;
    }
}
