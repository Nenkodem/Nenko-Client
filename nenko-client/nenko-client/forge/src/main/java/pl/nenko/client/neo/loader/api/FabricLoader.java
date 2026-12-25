package pl.nenko.client.neo.loader.api;

import java.lang.reflect.Modifier;
import java.nio.file.Path;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;

public final class FabricLoader {
    private static final FabricLoader INSTANCE = new FabricLoader();

    public static FabricLoader getInstance() {
        return INSTANCE;
    }

    public Path getConfigDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    /** ModList.get().isLoaded(id) na starszym Forge, ModList.isLoaded(id) na nowszym. */
    public boolean isModLoaded(String id) {
        try {
            var method = ModList.class.getMethod("isLoaded", String.class);
            Object list = Modifier.isStatic(method.getModifiers()) ? null : ModList.class.getMethod("get").invoke(null);
            return (Boolean) method.invoke(list, id);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }
}
