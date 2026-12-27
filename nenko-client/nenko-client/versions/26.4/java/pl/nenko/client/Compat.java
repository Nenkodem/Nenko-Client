package pl.nenko.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientRegistryLayer;
import net.minecraft.client.multiplayer.CommonListenerCookie;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.objects.PlayerSprite;
import net.minecraft.server.ServerLinks;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.component.ResolvableProfile;

import java.nio.file.Path;

/**
 * Warstwa zgodnosci: wszystko, co ma inne API w roznych wersjach Minecrafta, jest tutaj.
 * Dla starszych wersji ten plik jest zastepowany przez versions/&lt;wersja&gt;/java/pl/nenko/client/Compat.java.
 * Ta wersja: Minecraft 1.21.11.
 */
public final class Compat {
    private Compat() {
    }

    public static void openFolder(Path dir) {
        com.mojang.blaze3d.Blaze3D.openPath(dir);
    }

    /** Callback rysowania obiektow swiata (podswietlanie blokow). */
    public interface WorldBlocks {
        void render(PoseStack poseStack, Object consumers, Vec3 cameraPos);
    }

    public static void filter(net.minecraft.client.gui.components.EditBox box, java.util.function.Predicate<String> filter) {
        ((FilterBox) box).nenko$setFilter(filter);
    }

    /** Zbiera krawedzie do narysowania w tej klatce (26.2+: rysowanie przez submit, nie przez bufor). */
    private static final class Lines {
        final java.util.List<Object[]> items = new java.util.ArrayList<>();
    }

    private static Lines current = new Lines();

    public static Object lines(Object consumers) {
        return current;
    }

    public static void renderShape(PoseStack poseStack, Object lines, VoxelShape shape,
                                   double x, double y, double z, int color, float width) {
        ((Lines) lines).items.add(new Object[]{shape, x, y, z, color, width});
    }

    public static void registerWorldRender(WorldBlocks r) {
        net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
            current = new Lines();
            Lines frame = current;
            r.render(context.poseStack(), context.submitNodeCollector(),
                    Minecraft.getInstance().gameRenderer.mainCamera().position());
            if (frame.items.isEmpty()) {
                return;
            }
            context.submitNodeCollector().submitCustomGeometry(context.poseStack(),
                    net.minecraft.client.renderer.rendertype.RenderTypes.lines(), (pose, vc) -> {
                        for (Object[] it : frame.items) {
                            VoxelShape shape = (VoxelShape) it[0];
                            double ox = (Double) it[1];
                            double oy = (Double) it[2];
                            double oz = (Double) it[3];
                            int color = (Integer) it[4];
                            float width = (Float) it[5];
                            shape.forAllEdges((x1, y1, z1, x2, y2, z2) -> {
                                float nx = (float) (x2 - x1);
                                float ny = (float) (y2 - y1);
                                float nz = (float) (z2 - z1);
                                float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                                if (len > 0) {
                                    nx /= len;
                                    ny /= len;
                                    nz /= len;
                                }
                                vc.addVertex(pose, (float) (x1 + ox), (float) (y1 + oy), (float) (z1 + oz))
                                        .setColor(color).setNormal(pose, nx, ny, nz).setLineWidth(width);
                                vc.addVertex(pose, (float) (x2 + ox), (float) (y2 + oy), (float) (z2 + oz))
                                        .setColor(color).setNormal(pose, nx, ny, nz).setLineWidth(width);
                            });
                        }
                    });
        });
    }

    /** F1 (ukryty interfejs). */
    public static boolean hudHidden() {
        return Minecraft.getInstance().gameRenderer.gameRenderState().guiRenderState.isHudHidden;
    }

    /** Styl z czcionka nenkoclient:icons. */
    public static Style iconStyle() {
        return Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath("nenkoclient", "icons")))
                .withColor(0xFFFFFF);
    }

    /** {nazwa, uuid bez myslnikow} albo null gdy nie znaleziono. */
    public static String[] lookupProfile(Minecraft mc, String name) {
        java.util.Optional<com.mojang.authlib.services.response.NameAndId> found =
                mc.services().profileRepository().findProfileByName(name);
        if (found.isEmpty()) return null;
        return new String[]{found.get().name(), found.get().id().toString().replace("-", "")};
    }

    public static String playerUuid(PlayerInfo info) {
        return info.getProfile().id().toString().replace("-", "");
    }

    private static KeyMapping.Category category;

    public static KeyMapping keyMapping(String name, int key) {
        if (category == null) {
            category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("nenkoclient", "main"));
        }
        return new KeyMapping(name, com.mojang.blaze3d.platform.InputConstants.Type.KEYBOARD, key, category);
    }

    public static long windowHandle(com.mojang.blaze3d.platform.Window window) {
        return window.handle();
    }

    public static void fetchSkin(Minecraft mc, java.util.UUID id, String name, java.util.function.Consumer<PlayerSkin> out) {
        com.mojang.authlib.GameProfile profile = new com.mojang.authlib.GameProfile(id, name);
        var result = mc.services().sessionService().fetchProfile(id, true);
        if (result != null) {
            profile = result.profile();
        }
        mc.getSkinManager().get(profile).thenAccept(opt -> opt.ifPresent(out));
    }

    public static CommonListenerCookie cookie(Minecraft mc, com.mojang.authlib.GameProfile profile) {
        return new CommonListenerCookie(new LevelLoadTracker(), profile,
                mc.getTelemetryManager().createWorldSessionManager(false, java.time.Duration.ZERO, null, null),
                ClientRegistryLayer.createRegistryAccess().compositeAccess(), FeatureFlags.DEFAULT_FLAGS, null,
                // od 26.3 gra wymaga danych serwera, gdy nie ma swiata jednoosobowego
                new net.minecraft.client.multiplayer.ServerData("Replay", "localhost",
                        net.minecraft.client.multiplayer.ServerData.Type.OTHER),
                new TitleScreen(), new java.util.HashMap<>(), null, java.util.Map.of(), ServerLinks.EMPTY,
                new java.util.HashMap<>(), false, net.minecraft.commands.SuggestionBox.EMPTY);
    }

    public static String playerName(PlayerInfo info) {
        return info.getProfile().name();
    }

    /** Glowa gracza przed wiadomoscia na czacie (jesli wersja to wspiera). */
    public static Component chatHead(PlayerInfo info, Component message) {
        Component head = Component.object(new PlayerSprite(ResolvableProfile.createResolved(info.getProfile()), true));
        return Component.empty().append(head).append(Component.literal(" ")).append(message);
    }

    public static void registerHud(java.util.function.Consumer<net.minecraft.client.gui.GuiGraphicsExtractor> r) {
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.attachElementBefore(
                net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("nenkoclient", "hud"), g -> r.accept(g));
    }

    /** Przebudowa widocznych chunkow (po zmianie ustawien wygladu blokow). */
    public static void reloadChunks() {
        net.minecraft.client.Minecraft.getInstance().levelExtractor.allChanged();
    }

    /** HUD nad wszystkimi elementami gry. */
    public static void registerTopHud(java.util.function.Consumer<net.minecraft.client.gui.GuiGraphicsExtractor> r) {
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("nenkoclient", "top"), g -> r.accept(g));
    }

    /** Zaczyna nowa warstwe GUI: to, co rysowane dalej, przykrywa wczesniejsze napisy (okienka na wierzchu). */
    public static void nextStratum(net.minecraft.client.gui.GuiGraphicsExtractor graphics) {
        graphics.nextStratum();
    }

    /** Zrzut glownego bufora klatki (do FaceTime); out dostaje obraz, ktory musi sam zamknac. */
    public static void capture(java.util.function.Consumer<com.mojang.blaze3d.platform.NativeImage> out) {
        net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().gameRenderer.mainRenderTarget(), out);
    }

    /** Rysowanie nad zawartoscia ekranu (od 1.21.6 kolejnosc wynika z kolejnosci rysowania). */
    public static void overlayBegin(net.minecraft.client.gui.GuiGraphicsExtractor g) {
        g.nextStratum(); // nowa warstwa: napisy i przedmioty spod spodu nie przebijaja przez panel
    }

    public static void overlayEnd(net.minecraft.client.gui.GuiGraphicsExtractor g) {
    }

    public static void itemTooltip(net.minecraft.client.gui.GuiGraphicsExtractor g, net.minecraft.client.gui.Font font, net.minecraft.world.item.ItemStack stack, int x, int y) {
        g.setTooltipForNextFrame(font, stack, x, y);
    }

    /** Wiadomosc nad paskiem (true) albo w czacie (false). */
    public static void message(net.minecraft.world.entity.player.Player player, Component text, boolean overlay) {
        if (player instanceof net.minecraft.client.player.LocalPlayer lp) {
            if (overlay) {
                lp.sendOverlayMessage(text);
            } else {
                lp.sendSystemMessage(text);
            }
        }
    }
}
