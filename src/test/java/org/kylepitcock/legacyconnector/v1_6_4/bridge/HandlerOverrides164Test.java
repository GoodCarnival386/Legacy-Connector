package org.kylepitcock.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_6_4.net.minecraft.network.packet.Packet10Flying;
import legacyconnector.v1_7_10.net.minecraft.network.NetHandlerPlayServer;
import org.junit.jupiter.api.Test;

/**
 * A 1.6.4 mod's handler subclass that overrides handleFlying wraps the host's handling of the movement packet: code before its super call runs
 * before it, code after after it (Smart Moving 14.6 turns its hunger batch on and off around it). An override without super swallows the
 * packet; a failing one leaves it to the host once.
 */
class HandlerOverrides164Test {
    static final List<String> LOG = new ArrayList<>();

    static class Wrapping extends NetHandlerPlayServer {
        Wrapping() {
            super(null, null, null);
        }

        @Override
        public void handleFlying(Packet10Flying packet) {
            LOG.add("before");
            super.handleFlying(packet);
            LOG.add("after");
        }
    }

    static class Swallowing extends NetHandlerPlayServer {
        Swallowing() {
            super(null, null, null);
        }

        @Override
        public void handleFlying(Packet10Flying packet) {
            LOG.add("swallowed");
        }
    }

    static class Failing extends NetHandlerPlayServer {
        Failing() {
            super(null, null, null);
        }

        @Override
        public void handleFlying(Packet10Flying packet) {
            throw new IllegalStateException("mod bug");
        }
    }

    @Test
    void theOverrideWrapsTheHostsHandling() {
        LOG.clear();
        var h = new Wrapping();
        var packet = new Packet10Flying(true);
        HandlerOverrides164.dispatch(packet, () -> LOG.add("host"), () -> h.handleFlying(packet));
        assertEquals(List.of("before", "host", "after"), LOG);
        assertFalse(HandlerOverrides164.reentering(), "the reentry mark is cleared");
    }

    @Test
    void anOverrideWithoutSuperSwallowsThePacket() {
        LOG.clear();
        var h = new Swallowing();
        var packet = new Packet10Flying(true);
        HandlerOverrides164.dispatch(packet, () -> LOG.add("host"), () -> h.handleFlying(packet));
        assertEquals(List.of("swallowed"), LOG);
    }

    @Test
    void aFailingOverrideLeavesThePacketToTheHostOnce() {
        LOG.clear();
        var h = new Failing();
        var packet = new Packet10Flying(true);
        HandlerOverrides164.dispatch(packet, () -> LOG.add("host"), () -> h.handleFlying(packet));
        assertEquals(List.of("host"), LOG);
    }

    @Test
    void aSuperCallWithAnotherPacketDoesNotRunTheHost() {
        LOG.clear();
        var packet = new Packet10Flying(true);
        HandlerOverrides164.dispatch(packet, () -> LOG.add("host"), () -> new NetHandlerPlayServer(null, null, null).handleFlying(new Packet10Flying(false)));
        assertEquals(List.of(), LOG);
    }

    @Test
    void onlySubclassesThatOverrideAreDispatched() {
        assertTrue(HandlerOverrides164.overridesFlying(Wrapping.class));
        assertFalse(HandlerOverrides164.overridesFlying(NetHandlerPlayServer.class));
    }
}
