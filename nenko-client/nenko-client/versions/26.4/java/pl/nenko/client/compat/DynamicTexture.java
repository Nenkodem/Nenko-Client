package pl.nenko.client.compat;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.function.Supplier;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

/**
 * Zamiennik DynamicTexture dla Minecrafta 26.4+, gdzie tekstury rejestruje sie przez dostawcow.
 * Piksele zmienia sie w getPixels(), a upload() tworzy teksture od nowa z aktualnych pikseli.
 */
public class DynamicTexture {
    private final Supplier<String> label;
    private final NativeImage image;
    private TextureManager manager;
    private Identifier id;
    private TextureResources resources;

    public DynamicTexture(Supplier<String> label, NativeImage image) {
        this.label = label;
        this.image = image;
    }

    public NativeImage getPixels() {
        return image;
    }

    public static void register(TextureManager manager, Identifier id, DynamicTexture texture) {
        texture.manager = manager;
        texture.id = id;
        texture.upload();
    }

    public void upload() {
        if (manager == null) {
            return;
        }
        if (resources != null) {
            resources.close();
        }
        resources = TextureResources.from2dImage(label, image);
        manager.registerProvider(id, new ExternalTextureProvider(resources));
    }
}
