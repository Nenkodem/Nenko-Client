package pl.nenko.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientRegistryLayer;
import net.minecraft.client.multiplayer.CommonListenerCookie;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.world.flag.FeatureFlags;

import java.nio.file.Path;

/** Warstwa zgodnosci: Minecraft 1.20.4. */
public final class Compat {
    private Compat() {
    }

    public static VertexConsumer lines(MultiBufferSource consumers) {
        return consumers.getBuffer(RenderType.lines());
    }

    public static void endLines(MultiBufferSource.BufferSource source) {
        source.endBatch(RenderType.lines());
    }

    public static void renderShape(PoseStack poseStack, VertexConsumer lines, VoxelShape shape,
                                   double x, double y, double z, int color, float width) {
        com.mojang.blaze3d.vertex.PoseStack.Pose pose = poseStack.last();
        shape.forAllEdges((x1, y1, z1, x2, y2, z2) -> {
            float dx = (float) (x2 - x1);
            float dy = (float) (y2 - y1);
            float dz = (float) (z2 - z1);
            float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (len == 0f) {
                return;
            }
            dx /= len;
            dy /= len;
            dz /= len;
            vertex(lines, pose, (float) (x1 + x), (float) (y1 + y), (float) (z1 + z), color, dx, dy, dz);
            vertex(lines, pose, (float) (x2 + x), (float) (y2 + y), (float) (z2 + z), color, dx, dy, dz);
        });
    }

    private static void vertex(VertexConsumer lines, PoseStack.Pose pose, float x, float y, float z, int color,
                               float nx, float ny, float nz) {
        lines.vertex(pose.pose(), x, y, z)
                .color((color >> 16) & 0xFF, (color >> 8) & 0xFF, color & 0xFF, color >>> 24)
                .normal(pose.normal(), nx, ny, nz)
                .endVertex();
    }

    public static void openFolder(Path dir) {
        net.minecraft.Util.getPlatform().openFile(dir.toFile());
    }

    public interface WorldBlocks {
        void render(PoseStack poseStack, MultiBufferSource consumers, Vec3 cameraPos);
    }

    public static void registerWorldRender(WorldBlocks r) {
        WorldRenderEvents.AFTER_TRANSLUCENT.register(context ->
                r.render(context.matrixStack(), context.consumers(), context.camera().getPosition()));
    }

    public static Style iconStyle() {
        return Style.EMPTY.withFont(new ResourceLocation("nenkoclient", "icons"))
                .withColor(0xFFFFFF);
    }

    public static String[] lookupProfile(Minecraft mc, String name) {
        final com.mojang.authlib.GameProfile[] found = new com.mojang.authlib.GameProfile[1];
        new com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService(java.net.Proxy.NO_PROXY)
                .createProfileRepository().findProfilesByNames(new String[]{name}, new com.mojang.authlib.ProfileLookupCallback() {
                    @Override
                    public void onProfileLookupSucceeded(com.mojang.authlib.GameProfile profile) {
                        found[0] = profile;
                    }

                    @Override
                    public void onProfileLookupFailed(String profileName, Exception exception) {
                    }
                });
        if (found[0] == null) return null;
        return new String[]{found[0].getName(), found[0].getId().toString().replace("-", "")};
    }

    public static String playerUuid(PlayerInfo info) {
        return info.getProfile().getId().toString().replace("-", "");
    }

    public static KeyMapping keyMapping(String name, int key) {
        return new KeyMapping(name, com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM, key, "key.categories.nenkoclient");
    }

    public static long windowHandle(com.mojang.blaze3d.platform.Window window) {
        return window.getWindow();
    }

    public static void fetchSkin(Minecraft mc, java.util.UUID id, String name, java.util.function.Consumer<PlayerSkin> out) {
        com.mojang.authlib.GameProfile profile = new com.mojang.authlib.GameProfile(id, name);
        var result = mc.getMinecraftSessionService().fetchProfile(id, true);
        if (result != null) {
            profile = result.profile();
        }
        mc.getSkinManager().getOrLoad(profile).thenAccept(out);
    }

    public static CommonListenerCookie cookie(Minecraft mc, com.mojang.authlib.GameProfile profile) {
        return new CommonListenerCookie(profile,
                mc.getTelemetryManager().createWorldSessionManager(false, java.time.Duration.ZERO, null),
                ClientRegistryLayer.createRegistryAccess().compositeAccess(), FeatureFlags.DEFAULT_FLAGS, null, null,
                new TitleScreen());
    }

    public static String playerName(PlayerInfo info) {
        return info.getProfile().getName();
    }

    /** Ta wersja nie ma obiektow-glow w czacie: wiadomosc bez zmian. */
    public static Component chatHead(PlayerInfo info, Component message) {
        return message;
    }

    public static void registerHud(java.util.function.Consumer<net.minecraft.client.gui.GuiGraphics> r) {
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((g, d) -> r.accept(g));
    }

    /** Przebudowa widocznych chunkow (po zmianie ustawien wygladu blokow). */
    public static void reloadChunks() {
        net.minecraft.client.Minecraft.getInstance().levelRenderer.allChanged();
    }

    /** HUD nad wszystkimi elementami gry. */
    public static void registerTopHud(java.util.function.Consumer<net.minecraft.client.gui.GuiGraphics> r) {
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((g, d) -> r.accept(g));
    }

    /** Zaczyna nowa warstwe GUI: to, co rysowane dalej, przykrywa wczesniejsze napisy (okienka na wierzchu). */
    public static void nextStratum(net.minecraft.client.gui.GuiGraphics graphics) {
        // 1.21.5: brak warstw GUI, kolejnosc rysowania zalezy od kolejnosci wywolan
    }

    /** Zrzut glownego bufora klatki (do FaceTime); out dostaje obraz, ktory musi sam zamknac. */
    public static void capture(java.util.function.Consumer<com.mojang.blaze3d.platform.NativeImage> out) {
        out.accept(net.minecraft.client.Screenshot.takeScreenshot(net.minecraft.client.Minecraft.getInstance().getMainRenderTarget()));
    }

    /** Do 1.21.5 elementy maja glebokosc Z, wiec nakladka musi byc wyzej niz przedmioty ekranu. */
    public static void overlayBegin(net.minecraft.client.gui.GuiGraphics g) {
        g.pose().pushPose();
        g.pose().translate(0f, 0f, 400f);
    }

    public static void overlayEnd(net.minecraft.client.gui.GuiGraphics g) {
        g.pose().popPose();
    }

    public static void itemTooltip(net.minecraft.client.gui.GuiGraphics g, net.minecraft.client.gui.Font font, net.minecraft.world.item.ItemStack stack, int x, int y) {
        g.renderTooltip(font, stack, x, y);
    }

    /** Zawartosc shulkera itp. z NBT przedmiotu (bez komponentow); null, gdy pusto. */
    public static java.util.List<net.minecraft.world.item.ItemStack> container(net.minecraft.world.item.ItemStack stack) {
        net.minecraft.nbt.CompoundTag tag = stack.getTag();
        if (tag == null) return null;
        net.minecraft.nbt.CompoundTag data = tag.getCompound("BlockEntityTag");
        if (!data.contains("Items", 9)) return null;
        net.minecraft.core.NonNullList<net.minecraft.world.item.ItemStack> list =
                net.minecraft.core.NonNullList.withSize(54, net.minecraft.world.item.ItemStack.EMPTY);
        net.minecraft.world.ContainerHelper.loadAllItems(data, list);
        int last = -1;
        for (int i = 0; i < list.size(); i++) {
            if (!list.get(i).isEmpty()) last = i;
        }
        if (last < 0) return null;
        return new java.util.ArrayList<>(list.subList(0, Math.max(last + 1, 27)));
    }

    /** 1.20.2 i 1.20.4 otwieraja swiat innymi metodami (jeden jar), wiec szukamy ich po typach parametrow. */
    public static void reopenWorld(Minecraft mc, String id) {
        Object flows = mc.createWorldOpenFlows();
        try {
            for (java.lang.reflect.Method m : flows.getClass().getMethods()) {
                if (m.getReturnType() != void.class || m.getParameterCount() != 2) continue;
                Class<?>[] p = m.getParameterTypes();
                if (p[0] == String.class && p[1] == Runnable.class) {
                    m.invoke(flows, id, (Runnable) () -> mc.setScreen(new TitleScreen()));
                    return;
                }
                if (p[0] == net.minecraft.client.gui.screens.Screen.class && p[1] == String.class) {
                    m.invoke(flows, new TitleScreen(), id);
                    return;
                }
            }
            NenkoClient.LOGGER.warn("Replay: nie znaleziono metody otwierajacej swiat");
        } catch (Exception e) {
            NenkoClient.LOGGER.warn("Replay: nie udalo sie wrocic do swiata", e);
        }
    }
}
