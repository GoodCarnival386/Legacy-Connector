package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.player.PlayerSetSpawnEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.AServerPlayer;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** Up to 1.12.2 each dimension had its own spawn point, and the one of the dimension respawned in decided. */
class SpawnPointsTest {
    private static final ResourceKey<Level> LAND = land("land"), OTHER = land("other");
    private static final BlockPos HOME = new BlockPos(1, 64, 1), AWAY = new BlockPos(9, 70, 9);

    @BeforeAll
    static void boot() {
        GameForTests.living();
        SpawnPoints.old(location -> "spawnpointstest".equals(location.getNamespace()));
    }

    private static ResourceKey<Level> land(String name) {
        return ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("spawnpointstest", name));
    }

    private static ServerPlayer player() throws ReflectiveOperationException {
        return AServerPlayer.of(BlocksLevel.of(Map.of()), GameType.SURVIVAL);
    }

    @Test
    void aPointInAModsDimensionLeavesTheBedAtHome() throws ReflectiveOperationException {
        var player = player();
        SpawnPoints.set(player, Level.OVERWORLD, HOME, false);
        SpawnPoints.set(player, LAND, AWAY, true);
        assertEquals(HOME, player.getRespawnPosition());
        assertEquals(Level.OVERWORLD, player.getRespawnDimension());
        assertEquals(new SpawnPoints.Point(HOME, false), SpawnPoints.of(player, Level.OVERWORLD));
        assertEquals(new SpawnPoints.Point(AWAY, true), SpawnPoints.of(player, LAND));
        assertEquals(new SpawnPoints.Point(AWAY, true), SpawnPoints.of(player, 7, key -> key.equals(LAND) ? 7 : 0));
        assertNull(SpawnPoints.of(player, OTHER));
        SpawnPoints.set(player, LAND, null, false);
        assertNull(SpawnPoints.of(player, LAND));
        SpawnPoints.set(player, Level.OVERWORLD, null, false);
        assertNull(player.getRespawnPosition());
    }

    @Test
    void aWorldSavedBeforeKeepsItsPoint() throws ReflectiveOperationException {
        var player = player();
        player.setRespawnPosition(LAND, AWAY, 0.0F, true, false);
        assertEquals(LAND, player.getRespawnDimension());
        SpawnPoints.keepSaved(player);
        assertNull(player.getRespawnPosition());
        assertEquals(new SpawnPoints.Point(AWAY, true), SpawnPoints.of(player, LAND));
        // the bed at home is not touched
        player.setRespawnPosition(Level.OVERWORLD, HOME, 0.0F, false, false);
        SpawnPoints.keepSaved(player);
        assertEquals(HOME, player.getRespawnPosition());
    }

    /** The game copies only this part of a player's own data to the player made after a death. */
    @Test
    void thePointsLieWhereDeathLeavesThem() {
        var data = new CompoundTag();
        SpawnPoints.put(data, LAND, AWAY, false);
        SpawnPoints.put(data, OTHER, HOME, true);
        assertEquals(Set.of("PlayerPersisted"), data.getAllKeys());
        SpawnPoints.put(data, LAND, null, false);
        assertNull(SpawnPoints.get(data, LAND));
        assertEquals(new SpawnPoints.Point(HOME, true), SpawnPoints.get(data, OTHER));
    }

    @Test
    void aBedSleptInThereIsThatDimensionsToo() throws ReflectiveOperationException {
        var player = player();
        var there = new PlayerSetSpawnEvent(player, LAND, AWAY, false);
        SpawnPoints.onSet(there);
        assertTrue(there.isCanceled());
        assertEquals(new SpawnPoints.Point(AWAY, false), SpawnPoints.of(player, LAND));
        // a respawn anchor in the Nether stays the game's own
        var nether = new PlayerSetSpawnEvent(player, Level.NETHER, AWAY, false);
        SpawnPoints.onSet(nether);
        assertFalse(nether.isCanceled());
    }

    @Test
    void aForcedPointNeedsRoomAndAnyOtherABed() throws ReflectiveOperationException {
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        blocks.put(HOME, Blocks.STONE.defaultBlockState());
        var level = BlocksLevel.of(blocks);
        assertEquals(70.1D, SpawnPoints.spot(level, new SpawnPoints.Point(AWAY, true)).y, 1.0E-9D);
        assertNull(SpawnPoints.spot(level, new SpawnPoints.Point(AWAY, false)));
        assertNull(SpawnPoints.spot(level, new SpawnPoints.Point(HOME, true)));
    }
}
