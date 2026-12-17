package pl.nenko.client;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;

import java.lang.reflect.Constructor;
import java.lang.reflect.RecordComponent;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Peleryna Nenko Client (i wersja na elytre, zastepuje zwykla elytre). Podmienia tekstury w skorce gracza.
 * Skorka jest odtwarzana refleksja, bo konstruktor PlayerSkin rozni sie miedzy wersjami Minecrafta.
 */
public final class CapeManager {
    /** Wlasciciele (UUID bez myslnikow): Nenkodemm i xNenko. */
    private static final Set<String> OWNERS = Set.of(
            "5629489e3a0843069dfd71d272f360d2",
            "59ffd0310973449c972a703529f19d46");

    private static final Identifier CAPE = Identifier.fromNamespaceAndPath("nenkoclient", "textures/cape/nenko.png");
    private static final Identifier ELYTRA = Identifier.fromNamespaceAndPath("nenkoclient", "textures/cape/nenko_elytra.png");

    /** Krotkie id tekstur (bez "textures/" i ".png") - tego wymaga ClientAsset.ResourceTexture w 1.21.9+. */
    private static final Identifier CAPE_ID = Identifier.fromNamespaceAndPath("nenkoclient", "cape/nenko");
    private static final Identifier ELYTRA_ID = Identifier.fromNamespaceAndPath("nenkoclient", "cape/nenko_elytra");

    private static final Map<UUID, PlayerSkin[]> CACHE = new HashMap<>();
    private static boolean failed;
    /** Ustawiane na czas rysowania podgladu w oknie kosmetykow: pokazuje pelerynke nawet gdy niezalozona. */
    public static volatile boolean previewForce;

    private CapeManager() {
    }

    public static boolean owns(UUID id) {
        return OWNERS.contains(id.toString().replace("-", ""));
    }

    public static boolean ownsSelf() {
        return net.minecraft.client.Minecraft.getInstance().getUser() != null
                && owns(net.minecraft.client.Minecraft.getInstance().getUser().getProfileId());
    }

    /** Czy peleryna jest zalozona: u siebie wg ustawienia, u innych wg backendu. */
    public static boolean worn(UUID id) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.getUser() != null && id.equals(mc.getUser().getProfileId())) {
            return ClientSettings.capeOn || previewForce;
        }
        return NenkoNet.capeWorn(id);
    }

    public static PlayerSkin apply(UUID id, PlayerSkin base) {
        if (base == null || failed || !owns(id) || !worn(id)) {
            return base;
        }
        PlayerSkin[] cached = CACHE.get(id);
        if (cached != null && cached[0] == base) {
            return cached[1];
        }
        PlayerSkin result = base;
        try {
            // Nazw skladowych nie da sie uzywac (w grze sa zamienione), wiec bierzemy je wg typu i kolejnosci:
            // skladowe tego samego typu co pierwsza (tekstury) to kolejno: ciala, peleryna, elytra.
            RecordComponent[] components = PlayerSkin.class.getRecordComponents();
            Class<?>[] types = new Class<?>[components.length];
            Object[] values = new Object[components.length];
            Class<?> textureType = components[0].getType();
            int textureIndex = 0;
            for (int i = 0; i < components.length; i++) {
                types[i] = components[i].getType();
                Object value = components[i].getAccessor().invoke(base);
                if (types[i] == textureType) {
                    if (textureIndex == 1) {
                        value = make(types[i], CAPE, CAPE_ID);
                    } else if (textureIndex == 2) {
                        value = make(types[i], ELYTRA, ELYTRA_ID);
                    }
                    textureIndex++;
                }
                values[i] = value;
            }
            Constructor<PlayerSkin> constructor = PlayerSkin.class.getDeclaredConstructor(types);
            constructor.setAccessible(true);
            result = constructor.newInstance(values);
        } catch (Throwable t) {
            failed = true;
            NenkoClient.LOGGER.warn("Nenko cape: nie udalo sie podmienic skorki", t);
        }
        CACHE.put(id, new PlayerSkin[]{base, result});
        return result;
    }

    /** Buduje wartosc skladowej skorki: albo sam Identifier, albo ClientAsset.ResourceTexture (1.21.9+). */
    private static Object make(Class<?> type, Identifier id, Identifier shortId) throws Exception {
        if (type.isInstance(id)) {
            return id;
        }
        Class<?> outer = type.getEnclosingClass() != null ? type.getEnclosingClass() : type;
        Constructor<?> best = null;
        for (Class<?> c : outer.getDeclaredClasses()) {
            if (c.isInterface() || !type.isAssignableFrom(c)) {
                continue;
            }
            for (Constructor<?> k : c.getDeclaredConstructors()) {
                boolean allId = true;
                for (Class<?> p : k.getParameterTypes()) {
                    allId &= p == Identifier.class;
                }
                if (allId && k.getParameterCount() >= 1 && k.getParameterCount() <= 2
                        && (best == null || k.getParameterCount() < best.getParameterCount())) {
                    best = k;
                }
            }
        }
        if (best == null) {
            throw new IllegalStateException("no texture constructor for " + type);
        }
        best.setAccessible(true);
        return best.getParameterCount() == 1 ? best.newInstance(shortId) : best.newInstance(shortId, id);
    }
}
