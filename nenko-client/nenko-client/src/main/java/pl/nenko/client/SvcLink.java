package pl.nenko.client;

import java.util.Collection;
import java.util.UUID;

/**
 * Cienka warstwa na klienta Simple Voice Chat (przez refleksje, wiec bez zaleznosci w buildzie i bez zadnej wtyczki
 * na serwerze). Tworzy / dolacza do grupy SVC i wycisza mikrofon SVC. Kazde wywolanie jest zabezpieczone: gdy SVC
 * zmieni swoje wnetrze albo go nie ma, metody zwracaja false/null, a rozmowa leci przez przekaznik Nenko.
 */
public final class SvcLink {
    private static final String PKG = "de.maxhenkel.voicechat.";

    private SvcLink() {
    }

    private static Object invokeStatic(String cls, String method) throws Exception {
        return Class.forName(PKG + cls).getMethod(method).invoke(null);
    }

    private static Object call(Object target, String method) throws Exception {
        return target.getClass().getMethod(method).invoke(target);
    }

    private static void send(Object packet) throws Exception {
        Class<?> packetType = Class.forName(PKG + "net.Packet");
        Class.forName(PKG + "net.ClientServerNetManager").getMethod("sendToServer", packetType).invoke(null, packet);
    }

    /** SVC jest zaladowany, polaczony z glosowym serwerem i gotowy do grup. */
    public static boolean ready() {
        if (!ClientSettings.svcInstalled()) {
            return false;
        }
        try {
            Object client = invokeStatic("voice.client.ClientManager", "getClient");
            if (client == null) {
                return false;
            }
            Object conn = call(client, "getConnection");
            return conn != null && Boolean.TRUE.equals(call(conn, "isConnected"));
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean create(String name, String password) {
        try {
            Class<?> typeClass = Class.forName(PKG + "api.Group$Type");
            Object normal = typeClass.getField("NORMAL").get(null);
            Object packet = Class.forName(PKG + "net.CreateGroupPacket")
                    .getConstructor(String.class, String.class, typeClass).newInstance(name, password, normal);
            send(packet);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static UUID findGroup(String name) {
        try {
            Object manager = invokeStatic("voice.client.ClientManager", "getGroupManager");
            Collection<?> groups = (Collection<?>) call(manager, "getGroups");
            for (Object g : groups) {
                if (name.equals(call(g, "getName"))) {
                    return (UUID) call(g, "getId");
                }
            }
        } catch (Throwable ignored) {
            // SVC inny niz oczekiwany
        }
        return null;
    }

    public static boolean join(UUID id, String password) {
        try {
            Object packet = Class.forName(PKG + "net.JoinGroupPacket")
                    .getConstructor(UUID.class, String.class).newInstance(id, password);
            send(packet);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static void leave() {
        try {
            send(Class.forName(PKG + "net.LeaveGroupPacket").getConstructor().newInstance());
        } catch (Throwable ignored) {
            // nic
        }
    }

    /** Grupa, w ktorej jestesmy (null = zadna). */
    public static UUID currentGroup() {
        try {
            Object states = invokeStatic("voice.client.ClientManager", "getPlayerStateManager");
            return (UUID) call(states, "getGroupID");
        } catch (Throwable t) {
            return null;
        }
    }

    public static boolean isMuted() {
        try {
            Object states = invokeStatic("voice.client.ClientManager", "getPlayerStateManager");
            return Boolean.TRUE.equals(call(states, "isMuted"));
        } catch (Throwable t) {
            return false;
        }
    }

    public static void setMuted(boolean muted) {
        try {
            Object states = invokeStatic("voice.client.ClientManager", "getPlayerStateManager");
            states.getClass().getMethod("setMuted", boolean.class).invoke(states, muted);
        } catch (Throwable ignored) {
            // nic
        }
    }
}
