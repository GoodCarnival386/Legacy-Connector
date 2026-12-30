package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraftforge.client.event.PlayerSPPushOutOfBlocksEvent;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** What 1.12.2 handlers of the push-out event answer is used: stopped, or looked for at another height. */
class PushOut1122Test {
    private static final AABB BOX = new AABB(0.2, 64, 0.2, 0.8, 65.8, 0.8);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    public static final class Stops {
        @SubscribeEvent
        public void push(PlayerSPPushOutOfBlocksEvent event) {
            event.setCanceled(true);
        }
    }

    public static final class Lifts {
        @SubscribeEvent
        public void push(PlayerSPPushOutOfBlocksEvent event) {
            var b = event.getEntityBoundingBox();
            event.setEntityBoundingBox(new AxisAlignedBB(b.minX, b.minY + 0.5, b.minZ, b.maxX, b.maxY, b.maxZ));
        }
    }

    private static PushOut1122.Answer with(Object handler) {
        MinecraftForge.EVENT_BUS.register(handler);
        try {
            return PushOut1122.post(null, BOX);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(handler);
        }
    }

    @Test
    void aHandlerStopsThePush() {
        assertTrue(with(new Stops()).stopped());
        assertFalse(PushOut1122.post(null, BOX).stopped(), "nobody asks to stop it");
    }

    @Test
    void anotherBoxIsLookedForHigher() {
        assertEquals(new PushOut1122.Answer(false, 0.5), with(new Lifts()));
        assertEquals(new PushOut1122.Answer(false, 0.0), PushOut1122.post(null, BOX));
    }
}
