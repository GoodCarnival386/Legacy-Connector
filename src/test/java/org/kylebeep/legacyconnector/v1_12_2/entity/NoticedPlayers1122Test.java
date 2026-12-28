package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.world.level.GameType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.AServerPlayer;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122;

/** How far away 1.12.2's search for a player to attack finds one: less far when he sneaks, hardly when he is invisible. */
class NoticedPlayers1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
    }

    @Test
    void aSneakingOrInvisiblePlayerIsFoundFromNearer() throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of()).withWorldData().withServer();
        var player = AServerPlayer.of(level, GameType.SURVIVAL);
        player.setPos(10.0D, 64.0D, 0.0D);
        level.here = List.of(player);
        World world = WorldBridge1122.wrap(level);
        assertNotNull(world.getNearestAttackablePlayer(0.0D, 64.0D, 0.0D, 12.0D, 12.0D, null, null));
        assertNull(world.getNearestAttackablePlayer(0.0D, 64.0D, 0.0D, 9.0D, 12.0D, null, null));
        assertNull(world.getNearestAttackablePlayer(0.0D, 64.0D, 0.0D, 12.0D, 12.0D, p -> 0.5D, null), "half the distance for one the searcher takes for its own");
        player.setShiftKeyDown(true);
        assertNull(world.getNearestAttackablePlayer(0.0D, 64.0D, 0.0D, 12.0D, 12.0D, null, null), "9.6 blocks");
        assertNotNull(world.getNearestAttackablePlayer(0.0D, 64.0D, 0.0D, 13.0D, 13.0D, null, null), "10.4 blocks");
        player.setShiftKeyDown(false);
        player.setInvisible(true);
        assertNull(world.getNearestAttackablePlayer(0.0D, 64.0D, 0.0D, 100.0D, 100.0D, null, null), "without armour 7 of 100 blocks");
        assertNotNull(world.getNearestAttackablePlayer(4.0D, 64.0D, 0.0D, 100.0D, 100.0D, null, null));
    }

    /** What a mod's handler of the visibility event answers is a factor of the distance, never more than the search's own. */
    @Test
    void theVisibilityEventIsAFactor() throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of()).withWorldData().withServer();
        var player = AServerPlayer.of(level, GameType.SURVIVAL);
        var view = (legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer) org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122.wrap(player);
        double[] factor = {0.5D};
        org.kylebeep.legacyconnector.Visibility.with(e -> e.modifyVisibility(factor[0]), () -> {
            assertEquals(4.0D, legacyconnector.v1_12_2.net.minecraftforge.common.ForgeHooks.getPlayerVisibilityDistance(view, 8.0D, 16.0D));
            factor[0] = 3.0D;
            assertEquals(16.0D, legacyconnector.v1_12_2.net.minecraftforge.common.ForgeHooks.getPlayerVisibilityDistance(view, 8.0D, 16.0D));
        });
    }

    /** The handler learns which mob looks: a mod may hide its player from some mobs only. */
    @Test
    void theHandlerLearnsWhoLooks() throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of()).withWorldData().withServer();
        var player = AServerPlayer.of(level, GameType.SURVIVAL);
        player.setPos(10.0D, 64.0D, 0.0D);
        level.here = List.of(player);
        World world = WorldBridge1122.wrap(level);
        var fooled = AServerPlayer.of(level, GameType.SURVIVAL); // any entity will do
        org.kylebeep.legacyconnector.Visibility.with(e -> {
            if (e.getLookingEntity() == fooled) e.modifyVisibility(0.0D);
        }, () -> {
            assertNull(world.mcc$nearestAttackablePlayer(fooled, 0.0D, 64.0D, 0.0D, 16.0D, 16.0D, null, null));
            assertNotNull(world.mcc$nearestAttackablePlayer(player, 0.0D, 64.0D, 0.0D, 16.0D, 16.0D, null, null));
            assertNotNull(world.getNearestAttackablePlayer(0.0D, 64.0D, 0.0D, 16.0D, 16.0D, null, null));
        });
    }
}
