package pl.nenko.client;

/** Most miedzy GlobalsMixin a drugim renderem: powtarza ostatnie ustawienia shaderow dla innej kamery. */
public final class LocalViewGlobals {
    public interface Apply {
        void apply(int w, int h, Object view);
    }

    private static Apply last;
    private static int screenW;
    private static int screenH;

    private LocalViewGlobals() {
    }

    public static void remember(int w, int h, Apply apply) {
        screenW = w;
        screenH = h;
        last = apply;
    }

    static void second(int w, int h, Object view) {
        if (last != null) {
            last.apply(w, h, view);
        }
    }

    static void restore(Object view) {
        if (last != null) {
            last.apply(screenW, screenH, view);
        }
    }
}
