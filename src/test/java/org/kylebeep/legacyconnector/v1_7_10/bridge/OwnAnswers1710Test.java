package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.Event;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.SubscribeEvent;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.inventory.Container;
import legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_7_10.net.minecraftforge.event.entity.player.PlayerOpenContainerEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.Broken1710;
import testmod1710.OwnAnswers1710;

/** Questions 1.7.10's Forge asked the mods and the modern game does not: trees about the block in the way, a tick about the open container. */
class OwnAnswers1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.entities();
    }

    @Test
    void aTreeAsksTheBlockThatAnswers() {
        var yard = new Broken1710.Yard();
        assertEquals(true, TreeBlocks1710.answer(new OwnAnswers1710.Glow(), yard, 0, 70, 0));
        assertNull(TreeBlocks1710.answer(new OwnAnswers1710.Glow(), yard, 0, 60, 0), "no air there: the game's tags decide");
        assertEquals(true, TreeBlocks1710.answer(new OwnAnswers1710.Moss(), yard, 2, 60, 0));
        assertEquals(false, TreeBlocks1710.answer(new OwnAnswers1710.Moss(), yard, 3, 60, 0));
        assertNull(TreeBlocks1710.answer(new OwnAnswers1710.Plain(), yard, 0, 60, 0));
    }

    /** A container that is out of reach. */
    public static class Far extends Container {
        @Override
        public boolean canInteractWith(EntityPlayer player) {
            return false;
        }
    }

    public static class Keeper {
        public Event.Result answer = Event.Result.DEFAULT;
        public final List<Boolean> seen = new ArrayList<>();

        @SubscribeEvent
        public void onOpen(PlayerOpenContainerEvent event) {
            seen.add(event.canInteractWith);
            event.setResult(answer);
        }
    }

    @Test
    void aHandlerKeepsAContainerOpenOrClosesIt() {
        Keeper keeper = new Keeper();
        MinecraftForge.EVENT_BUS.register(keeper);
        try {
            assertFalse(OpenContainers1710.ask(new PlayerOpenContainerEvent(null, new Far()), false));
            assertTrue(OpenContainers1710.ask(new PlayerOpenContainerEvent(null, new Far()), true), "the menu's own answer stands");
            keeper.answer = Event.Result.ALLOW;
            assertTrue(OpenContainers1710.ask(new PlayerOpenContainerEvent(null, new Far()), false));
            keeper.answer = Event.Result.DENY;
            assertFalse(OpenContainers1710.ask(new PlayerOpenContainerEvent(null, new Far()), true));
            assertEquals(List.of(false, false, false, false), keeper.seen);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(keeper);
        }
    }

    /** Remembers the particles. */
    public static class Seen extends Broken1710.Yard {
        public final List<double[]> particles = new ArrayList<>();

        @Override
        public void spawnParticle(String name, double x, double y, double z, double vx, double vy, double vz) {
            assertEquals("portal", name);
            particles.add(new double[] {x, y, z, vx, vy, vz});
        }
    }

    @Test
    void aModsEnderChestDrawsItsParticlesFromTheCorners() {
        Seen world = new Seen();
        new OwnAnswers1710.Chest().randomDisplayTick(world, 10, 64, 20, new Random(5));
        assertEquals(3, world.particles.size());
        for (double[] p : world.particles) {
            assertEquals(0.25D, Math.abs(p[0] - 10.5D), 1.0E-9);
            assertEquals(0.25D, Math.abs(p[2] - 20.5D), 1.0E-9);
            assertTrue(p[1] >= 64.0D && p[1] < 65.0D);
            assertTrue((p[0] - 10.5D) * p[3] >= 0.0D, "away from the middle");
            assertTrue((p[2] - 20.5D) * p[5] >= 0.0D);
            assertTrue(Math.abs(p[4]) <= 0.0625D);
        }
    }
}
