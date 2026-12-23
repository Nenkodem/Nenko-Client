package pl.nenko.client.compat;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;
import java.util.function.Consumer;

public final class Skins {
    private Skins() {
    }

    public static PlayerSkin byId(UUID id) {
        return new PlayerSkin(DefaultPlayerSkin.getDefaultSkin(id), null, null, DefaultPlayerSkin.getSkinModelName(id));
    }

    public static PlayerSkin of(PlayerInfo info) {
        return new PlayerSkin(info.getSkinLocation(), info.getCapeLocation(), info.getElytraLocation(), info.getModelName());
    }

    /** Laduje tekstury profilu (watek gry); out dostaje kolejne, coraz pelniejsze wersje skorki. */
    public static void load(Minecraft mc, GameProfile profile, Consumer<PlayerSkin> out) {
        UUID id = profile.getId() != null ? profile.getId() : new UUID(0L, 0L);
        PlayerSkin[] current = {byId(id)};
        out.accept(current[0]);
        mc.getSkinManager().registerSkins(profile, (type, location, texture) -> {
            PlayerSkin s = current[0];
            if (type == MinecraftProfileTexture.Type.SKIN) {
                String model = texture.getMetadata("model");
                current[0] = new PlayerSkin(location, s.cape(), s.elytra(), model == null ? "default" : model);
            } else if (type == MinecraftProfileTexture.Type.CAPE) {
                current[0] = new PlayerSkin(s.texture(), location, s.elytra(), s.model());
            } else {
                current[0] = new PlayerSkin(s.texture(), s.cape(), location, s.model());
            }
            out.accept(current[0]);
        }, true);
    }
}
