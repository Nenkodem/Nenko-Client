package pl.nenko.client;

/** Ogolne ustawienia klienta (nie naleza do zadnej funkcji). Zapisuja sie w tym samym configu. */
public final class ClientSettings {
    /** Animacja wjazdu kafelkow po otwarciu menu. */
    public static boolean menuAnimations = true;

    /** Funkcje online (logo nad nickiem innych graczy z clientem, znajomi): wysylaja Twoj nick do serwera Nenko. */
    public static final boolean onlineFeatures = true;

    private ClientSettings() {
    }
}
