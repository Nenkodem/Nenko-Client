package pl.nenko.client.neo.fabric.api.client.message.v1;

import pl.nenko.client.neo.Event;

public final class ClientSendMessageEvents {
    public interface AllowCommand {
        boolean allow(String command);
    }

    public static final Event<AllowCommand> ALLOW_COMMAND = new Event<>();
}
