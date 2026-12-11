package pl.nenko.calls;

import de.maxhenkel.voicechat.api.BukkitVoicechatService;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.audiochannel.AudioChannel;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Nenko Client voice calls over Simple Voice Chat.
 *
 * Both players send "/nenkocall start <other>" (Nenko Client does this when a call is answered). When both did and both
 * are connected to Simple Voice Chat, the voice of each is delivered to the other through a static audio channel
 * (so it is heard at any distance) and is NOT distributed to bystanders. Each side gets a hidden chat marker
 * "[nenko:route:on]" / "[nenko:route:off]" that Nenko Client swallows; without the marker the client keeps using the
 * Nenko relay, so a failure here never leaves a call silent.
 */
public final class NenkoCalls extends JavaPlugin implements CommandExecutor, Listener {
    private final Map<UUID, UUID> wants = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> pairs = new ConcurrentHashMap<>();
    private final Set<UUID> muted = ConcurrentHashMap.newKeySet();
    private final Map<UUID, AudioChannel> channels = new ConcurrentHashMap<>();
    private volatile VoicechatServerApi api;

    @Override
    public void onEnable() {
        BukkitVoicechatService service = getServer().getServicesManager().load(BukkitVoicechatService.class);
        if (service == null) {
            getLogger().severe("Simple Voice Chat not found - NenkoCalls disabled.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        service.registerPlugin(new VoicePlugin());
        getCommand("nenkocall").setExecutor(this);
        getServer().getPluginManager().registerEvents(this, this);
    }

    private final class VoicePlugin implements VoicechatPlugin {
        @Override
        public String getPluginId() {
            return "nenkocalls";
        }

        @Override
        public void registerEvents(EventRegistration registration) {
            registration.registerEvent(VoicechatServerStartedEvent.class, e -> api = e.getVoicechat());
            registration.registerEvent(MicrophonePacketEvent.class, NenkoCalls.this::onMic);
        }
    }

    private void onMic(MicrophonePacketEvent event) {
        VoicechatConnection sender = event.getSenderConnection();
        VoicechatServerApi voice = api;
        if (sender == null || voice == null) {
            return;
        }
        UUID id = sender.getPlayer().getUuid();
        UUID peer = pairs.get(id);
        if (peer == null) {
            return;
        }
        event.cancel(); // private call: bystanders do not hear it
        if (muted.contains(id)) {
            return;
        }
        VoicechatConnection receiver = voice.getConnectionOf(peer);
        Player target = Bukkit.getPlayer(peer);
        if (receiver == null || target == null) {
            return;
        }
        AudioChannel channel = channels.computeIfAbsent(id,
                k -> voice.createStaticAudioChannel(UUID.randomUUID(), voice.fromServerLevel(target.getWorld()), receiver));
        if (channel == null) {
            return;
        }
        byte[] opus = event.getPacket().getOpusEncodedData();
        if (opus == null || opus.length == 0) {
            channel.flush();
        } else {
            channel.send(opus);
        }
    }

    private void mark(UUID id, boolean on) {
        Player p = Bukkit.getPlayer(id);
        if (p != null) {
            p.sendMessage("[nenko:route:" + (on ? "on" : "off") + "]");
        }
    }

    private void drop(UUID id) {
        UUID peer = pairs.remove(id);
        channels.remove(id);
        if (peer != null) {
            pairs.remove(peer);
            channels.remove(peer);
            mark(peer, false);
        }
        mark(id, false);
    }

    private void evaluate(UUID a, UUID b) {
        VoicechatServerApi voice = api;
        boolean mutual = b.equals(wants.get(a)) && a.equals(wants.get(b));
        boolean connected = voice != null && voice.getConnectionOf(a) != null && voice.getConnectionOf(b) != null;
        if (mutual && connected) {
            pairs.put(a, b);
            pairs.put(b, a);
            channels.remove(a);
            channels.remove(b);
            mark(a, true);
            mark(b, true);
        } else if (mutual) {
            mark(a, false);
            mark(b, false);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player) || args.length == 0) {
            return true;
        }
        UUID id = player.getUniqueId();
        switch (args[0].toLowerCase()) {
            case "start" -> {
                if (args.length < 2) {
                    return true;
                }
                Player other = Bukkit.getPlayerExact(args[1]);
                if (other == null || other.equals(player)) {
                    mark(id, false);
                    return true;
                }
                wants.put(id, other.getUniqueId());
                evaluate(id, other.getUniqueId());
            }
            case "stop" -> {
                wants.remove(id);
                muted.remove(id);
                drop(id);
            }
            case "mute" -> muted.add(id);
            case "unmute" -> muted.remove(id);
            default -> {
            }
        }
        return true;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        wants.remove(id);
        muted.remove(id);
        drop(id);
    }
}
