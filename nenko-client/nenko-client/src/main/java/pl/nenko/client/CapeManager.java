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

    private record Cached(PlayerSkin base, boolean cape, Identifier own, boolean slim, PlayerSkin result) {
    }

    private static final Map<UUID, Cached> CACHE = new HashMap<>();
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
        if (base == null || failed) {
            return base;
        }
        boolean cape = owns(id) && worn(id);
        // skin zmieniony w garderobie pokazujemy u siebie od razu, bez czekania na serwer
        Identifier own = self(id) ? SkinLibrary.changedSkin : null;
        boolean slim = SkinLibrary.changedSlim;
        if (!cape && own == null) {
            return base;
        }
        Cached cached = CACHE.get(id);
        if (cached != null && cached.base() == base && cached.cape() == cape && cached.own() == own
                && cached.slim() == slim) {
            return cached.result();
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
                    if (textureIndex == 0 && own != null) {
                        value = makeDynamic(types[i], own);
                    } else if (textureIndex == 1 && cape) {
                        value = make(types[i], CAPE, CAPE_ID);
                    } else if (textureIndex == 2 && cape) {
                        value = make(types[i], ELYTRA, ELYTRA_ID);
                    }
                    textureIndex++;
                } else if (own != null && types[i].isEnum()) {
                    // model rak: stale SLIM i WIDE
                    for (Object constant : types[i].getEnumConstants()) {
                        if (((Enum<?>) constant).name().equals(slim ? "SLIM" : "WIDE")) {
                            value = constant;
                        }
                    }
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
        CACHE.put(id, new Cached(base, cape, own, slim, result));
        return result;
    }

    private static boolean self(UUID id) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        return mc.player != null && id.equals(mc.player.getUUID())
                || mc.getUser() != null && id.equals(mc.getUser().getProfileId());
    }

    /** Jak make, ale dla tekstury wczytanej w pamieci: sciezka tekstury to dokladnie id (bez "textures/"). */
    private static Object makeDynamic(Class<?> type, Identifier id) throws Exception {
        if (type.isInstance(id)) {
            return id;
        }
        Class<?> outer = type.getEnclosingClass() != null ? type.getEnclosingClass() : type;
        for (Class<?> c : outer.getDeclaredClasses()) {
            if (c.isInterface() || !type.isAssignableFrom(c)) {
                continue;
            }
            for (Constructor<?> k : c.getDeclaredConstructors()) {
                Class<?>[] p = k.getParameterTypes();
                if (p.length == 2 && p[0] == Identifier.class && p[1] == Identifier.class) {
                    k.setAccessible(true);
                    return k.newInstance(id, id);
                }
            }
        }
        throw new IllegalStateException("no texture constructor for " + type);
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

    private static java.lang.reflect.Field[] cloakFields;
    private static boolean cloakTried;
    private static final Map<UUID, double[]> VEL = new HashMap<>();

    /** Pola "cloak" gracza (6 publicznych double) wg typu i kolejnosci, bo nazw nie ma w grze. */
    private static java.lang.reflect.Field[] cloak() {
        if (!cloakTried) {
            cloakTried = true;
            try {
                java.util.List<java.lang.reflect.Field> list = new java.util.ArrayList<>();
                Class<?> c = net.minecraft.world.entity.player.Player.class;
                while (c != null && c != net.minecraft.world.entity.LivingEntity.class) {
                    for (java.lang.reflect.Field f : c.getDeclaredFields()) {
                        if (f.getType() == double.class && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                            f.setAccessible(true);
                            list.add(f);
                        }
                    }
                    c = c.getSuperclass();
                }
                if (list.size() == 6) {
                    cloakFields = list.toArray(new java.lang.reflect.Field[0]);
                }
            } catch (Throwable ignored) {
            }
        }
        return cloakFields;
    }

    /** Sprezyste kolysanie peleryny: po kroku vanilli nadpisujemy pozycje peleryny prosta sprezyna z tlumieniem. */
    public static void physics(net.minecraft.world.entity.player.Player p) {
        if (!p.level().isClientSide() || !owns(p.getUUID()) || !worn(p.getUUID())) {
            return;
        }
        java.lang.reflect.Field[] f = cloak();
        if (f == null) {
            return;
        }
        try {
            double[] pos = {p.getX(), p.getY(), p.getZ()};
            double[] vel = VEL.computeIfAbsent(p.getUUID(), k -> new double[3]);
            for (int i = 0; i < 3; i++) {
                // kolejnosc pol: xCloakO,yCloakO,zCloakO,xCloak,yCloak,zCloak; "O" = pozycja sprzed tego ticku
                double prev = f[i].getDouble(p);
                double c = prev;
                if (Math.abs(pos[i] - c) > 10) {
                    c = pos[i];
                    vel[i] = 0;
                } else {
                    vel[i] = vel[i] * 0.85 + (pos[i] - c) * 0.07;
                    c += vel[i];
                }
                f[3 + i].setDouble(p, c);
            }
        } catch (Throwable t) {
            cloakFields = null;
        }
    }
}
