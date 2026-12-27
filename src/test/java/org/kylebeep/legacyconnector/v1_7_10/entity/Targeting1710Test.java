package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAITarget;
import legacyconnector.v1_7_10.net.minecraft.pathfinding.PathEntity;
import legacyconnector.v1_7_10.net.minecraft.pathfinding.PathNavigate;
import legacyconnector.v1_7_10.net.minecraft.pathfinding.PathPoint;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.world.level.GameType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.AServerPlayer;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** Whom 1.7.10's mobs notice, and whom they leave alone because no way leads there. */
class Targeting1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
    }

    @Test
    void aSneakingOrInvisiblePlayerIsFoundFromNearer() throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of()).withWorldData();
        var player = AServerPlayer.of(level, GameType.SURVIVAL);
        player.setPos(10.0D, 64.0D, 0.0D);
        level.here = List.of(player);
        World world = World.mcc$wrap(level);
        assertNotNull(world.getClosestVulnerablePlayer(0.0D, 64.0D, 0.0D, 12.0D));
        assertNull(world.getClosestVulnerablePlayer(0.0D, 64.0D, 0.0D, 9.0D));
        player.setShiftKeyDown(true);
        assertNull(world.getClosestVulnerablePlayer(0.0D, 64.0D, 0.0D, 12.0D), "9.6 blocks");
        assertNotNull(world.getClosestVulnerablePlayer(0.0D, 64.0D, 0.0D, 13.0D), "10.4 blocks");
        player.setShiftKeyDown(false);
        player.setInvisible(true);
        assertNull(world.getClosestVulnerablePlayer(0.0D, 64.0D, 0.0D, 100.0D), "without armour 7 of 100 blocks");
        assertNotNull(world.getClosestVulnerablePlayer(4.0D, 64.0D, 0.0D, 100.0D));
    }

    @Test
    void aModernModsHandlerHidesThePlayer() throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of()).withWorldData();
        var player = AServerPlayer.of(level, GameType.SURVIVAL);
        player.setPos(10.0D, 64.0D, 0.0D);
        level.here = List.of(player);
        World world = World.mcc$wrap(level);
        double[] factor = {0.5D};
        java.util.function.Consumer<net.neoforged.neoforge.event.entity.living.LivingEvent.LivingVisibilityEvent> handler = e -> e.modifyVisibility(factor[0]);
        var bus = net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        var shutdown = bus.getClass().getDeclaredField("shutdown");
        shutdown.setAccessible(true);
        boolean wasShutDown = shutdown.getBoolean(bus);
        bus.start(); // the game starts it once the mods are loaded
        bus.addListener(net.neoforged.neoforge.event.entity.living.LivingEvent.LivingVisibilityEvent.class, handler);
        try {
            assertNull(world.getClosestVulnerablePlayer(0.0D, 64.0D, 0.0D, 16.0D), "8 blocks");
            assertNotNull(world.getClosestVulnerablePlayer(0.0D, 64.0D, 0.0D, 21.0D), "10.5 blocks");
            factor[0] = 0.0D;
            assertNull(world.getClosestVulnerablePlayer(9.5D, 64.0D, 0.0D, 16.0D));
        } finally {
            bus.unregister(handler);
            shutdown.setBoolean(bus, wasShutDown);
        }
        assertNotNull(world.getClosestVulnerablePlayer(0.0D, 64.0D, 0.0D, 16.0D));
    }

    static final class Ways extends PathNavigate {
        PathEntity way;
        int asked;

        private Ways() {
            super(null, null);
        }

        @Override
        public PathEntity getPathToEntityLiving(Entity target) {
            asked++;
            return way;
        }
    }

    public static class Hunter extends EntityCreature {
        Ways ways;

        public Hunter(World world) {
            super(world);
        }

        @Override
        public PathNavigate getNavigator() {
            return ways != null ? ways : super.getNavigator();
        }
    }

    private static final class Hunt extends EntityAITarget {
        Hunt(EntityCreature owner, boolean nearbyOnly) {
            super(owner, false, nearbyOnly);
        }

        boolean suits(EntityLivingBase target) {
            return isSuitableTarget(target, false);
        }

        @Override
        public boolean shouldExecute() {
            return false;
        }
    }

    @Test
    void aHuntForTheReachableAsksForAWay() throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of());
        var hunter = HostedMob1710.in(Hunter.class, level);
        var prey = HostedMob1710.in(Hunter.class, level);
        prey.setPosition(5.5D, 64.0D, 3.5D);
        hunter.ways = Allocated.of(Ways.class);
        assertTrue(new Hunt(hunter, false).suits(prey), "one that takes any target");
        assertEquals(0, hunter.ways.asked);

        var hunt = new Hunt(hunter, true);
        assertFalse(hunt.suits(prey), "no way");
        assertFalse(hunt.suits(prey));
        assertEquals(1, hunter.ways.asked, "the answer holds for ten ticks and more");
        hunter.ways.way = new PathEntity(new PathPoint[] {new PathPoint(0, 64, 0), new PathPoint(4, 64, 2)});
        assertTrue(new Hunt(hunter, true).suits(prey), "the way ends a block beside it");
        hunter.ways.way = new PathEntity(new PathPoint[] {new PathPoint(0, 64, 0), new PathPoint(3, 64, 3)});
        assertFalse(new Hunt(hunter, true).suits(prey), "the way ends two blocks short");
    }
}
