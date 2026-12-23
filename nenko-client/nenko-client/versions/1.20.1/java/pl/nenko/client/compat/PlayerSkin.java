package pl.nenko.client.compat;

import net.minecraft.resources.ResourceLocation;

/** 1.20.1 nie ma klasy PlayerSkin: tekstury ciala, peleryny, elytry i nazwa modelu. */
public record PlayerSkin(ResourceLocation texture, ResourceLocation cape, ResourceLocation elytra, String model) {
}
