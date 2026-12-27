package pl.nenko.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.server.packs.resources.ReloadInstance;
import pl.nenko.client.mixin.LoadingOverlayAccessor;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * Bez ekranu ladowania zasobow: w swiecie, w menu i przy wchodzeniu na serwer zamiast niego jest maly pasek
 * w prawym dolnym rogu. Przy starcie gry nie ma jeszcze czego pokazac, wiec zamiast ekranu Mojanga jest
 * czarne tlo z tym samym paskiem. Ustawienie domyslnie wylaczone.
 */
public final class BackgroundReload {
    private static ReloadInstance reload;
    private static Consumer<Optional<Throwable>> onFinish;
    private static CompletableFuture<Void> queued;
    /** true po zakonczeniu ladowania przy starcie gry (pierwsze setOverlay(null)). */
    private static boolean started;

    private BackgroundReload() {
    }

    /** true = przejmujemy ladowanie i ekran ladowania sie nie pojawia. */
    public static boolean take(Object overlay) {
        if (overlay == null) {
            started = true;
        }
        if (!ClientSettings.backgroundLoading || !started || !(overlay instanceof LoadingOverlay) || reload != null) {
            return false;
        }
        LoadingOverlayAccessor access = (LoadingOverlayAccessor) overlay;
        reload = access.nenko$reload();
        onFinish = access.nenko$onFinish();
        return true;
    }

    /** Kolejne przeladowanie w trakcie tego w tle czeka, az pierwsze sie skonczy. null = mozna zaczynac. */
    public static CompletableFuture<Void> queue() {
        if (reload == null) {
            return null;
        }
        if (queued == null) {
            queued = new CompletableFuture<>();
        }
        return queued;
    }

    public static void tick(Minecraft mc) {
        if (reload == null || !reload.isDone()) {
            return;
        }
        ReloadInstance done = reload;
        Consumer<Optional<Throwable>> finish = onFinish;
        reload = null;
        onFinish = null;
        try {
            done.checkExceptions();
            finish.accept(Optional.empty());
        } catch (Throwable t) {
            finish.accept(Optional.of(t));
        }
        if (mc.screen != null) {
            mc.screen.resize(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
        }
        CompletableFuture<Void> next = queued;
        if (next != null) {
            queued = null;
            mc.reloadResourcePacks().whenComplete((result, error) -> {
                if (error != null) {
                    next.completeExceptionally(error);
                } else {
                    next.complete(null);
                }
            });
        }
    }

    /** Przy starcie gry: zamalowuje ekran ladowania i zostawia sam pasek (czcionki jeszcze nie ma). */
    public static void coverStartup(GuiGraphics graphics, ReloadInstance loading) {
        if (started || !ClientSettings.backgroundLoading) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        int right = mc.getWindow().getGuiScaledWidth() - 8;
        int bottom = mc.getWindow().getGuiScaledHeight() - 8;
        float progress = Math.max(0f, Math.min(1f, loading.getActualProgress()));
        Compat.overlayBegin(graphics);
        graphics.fill(0, 0, right + 8, bottom + 8, 0xFF000000);
        graphics.fill(right - 100, bottom - 3, right, bottom, 0xFF404040);
        graphics.fill(right - 100, bottom - 3, right - 100 + (int) (100 * progress), bottom, 0xFF55DD55);
        Compat.overlayEnd(graphics);
    }

    public static void render(GuiGraphics graphics) {
        if (reload == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float progress = Math.max(0f, Math.min(1f, reload.getActualProgress()));
        String text = Lang.t("Loading resources") + " " + (int) (progress * 100) + "%";
        int width = Math.max(110, mc.font.width(text) + 12);
        int x = mc.getWindow().getGuiScaledWidth() - width - 4;
        int y = mc.getWindow().getGuiScaledHeight() - 28;
        graphics.fill(x, y, x + width, y + 24, 0xC0101010);
        graphics.drawString(mc.font, text, x + 6, y + 5, 0xFFFFFFFF);
        graphics.fill(x + 6, y + 17, x + width - 6, y + 19, 0xFF404040);
        graphics.fill(x + 6, y + 17, x + 6 + (int) ((width - 12) * progress), y + 19, 0xFF55DD55);
    }
}
