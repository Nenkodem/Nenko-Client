package pl.nenko.client.neo.fabric.api.client.rendering.v1.world;

import pl.nenko.client.neo.Event;

public final class WorldRenderEvents {
    public interface BeforeTranslucent {
        void render(WorldRenderContext context);
    }

    public static final Event<BeforeTranslucent> BEFORE_TRANSLUCENT = new Event<>();
}
