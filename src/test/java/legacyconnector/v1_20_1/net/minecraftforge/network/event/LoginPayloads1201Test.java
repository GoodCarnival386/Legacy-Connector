package legacyconnector.v1_20_1.net.minecraftforge.network.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import java.util.List;
import legacyconnector.v1_20_1.net.minecraftforge.network.NetworkEvent;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import org.junit.jupiter.api.Test;

/** Forge's login payloads on an event channel: which listeners make a channel a login channel, and what the gather event collects. */
class LoginPayloads1201Test {
    public static final class Handler {
        @SubscribeEvent
        public void onGather(NetworkEvent.GatherLoginPayloadsEvent event) {
            event.add(new FriendlyByteBuf(Unpooled.wrappedBuffer(new byte[] {1, 2, 3})), ResourceLocation.fromNamespaceAndPath("test", "login"),
                    event.isLocal() ? "local" : "remote");
        }

        @SubscribeEvent
        public void onPayload(NetworkEvent.LoginPayloadEvent event) {
        }
    }

    public static final class PlayOnly {
        @SubscribeEvent
        public void onPayload(NetworkEvent.ServerCustomPayloadEvent event) {
        }
    }

    @Test
    void aLoginListenerMakesALoginChannel() {
        assertTrue(EventNetworkChannel.listensForLogin(new Handler()));
        assertFalse(EventNetworkChannel.listensForLogin(new PlayOnly()));
        assertFalse(EventNetworkChannel.listensForLogin(Handler.class), "a class registers its static methods only");
        assertTrue(EventNetworkChannel.isLoginEvent(NetworkEvent.LoginPayloadEvent.class));
        assertFalse(EventNetworkChannel.isLoginEvent(NetworkEvent.ClientCustomPayloadEvent.class));
    }

    @Test
    void theGatherEventCollectsEveryChannelsPayloadsInOrder() {
        EventNetworkChannel first = new EventNetworkChannel(ResourceLocation.fromNamespaceAndPath("test", "login"));
        first.registerObject(new Handler());
        EventNetworkChannel second = new EventNetworkChannel(ResourceLocation.fromNamespaceAndPath("test", "gather"));
        second.<NetworkEvent.GatherLoginPayloadsEvent>addGatherListener(e -> e.add(new FriendlyByteBuf(Unpooled.buffer()),
                ResourceLocation.fromNamespaceAndPath("test", "gather"), "second", false));
        EventNetworkChannel play = new EventNetworkChannel(ResourceLocation.fromNamespaceAndPath("test", "play"));
        play.registerObject(new PlayOnly());

        List<EventNetworkChannel> login = EventNetworkChannel.loginChannels();
        assertTrue(login.contains(first) && login.contains(second));
        assertFalse(login.contains(play));

        List<NetworkEvent.GatherLoginPayloadsEvent.Gathered> gathered = EventNetworkChannel.gather(List.of(first, second), true);
        assertEquals(2, gathered.size());
        assertEquals("local", gathered.get(0).context());
        assertEquals(3, gathered.get(0).data().readableBytes());
        assertTrue(gathered.get(0).needsResponse());
        assertEquals("second", gathered.get(1).context());
        assertFalse(gathered.get(1).needsResponse());
    }
}
