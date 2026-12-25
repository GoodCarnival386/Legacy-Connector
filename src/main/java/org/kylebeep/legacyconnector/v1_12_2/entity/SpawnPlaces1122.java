package org.kylebeep.legacyconnector.v1_12_2.entity;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_12_2.net.minecraft.entity.EntitySpawnPlacementRegistry;
import legacyconnector.v1_12_2.net.minecraft.entity.EnumCreatureType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import org.kylebeep.legacyconnector.v1_12_2.bridge.RuntimeApis1122;
import org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122;

/**
 * Where and how many of a 1.12.2 mod's mobs the natural spawner may place: the placement of the class ({@code EntitySpawnPlacementRegistry}: on the
 * ground, in water, or by a rule of the mod's own, like in lava), and the cap of a creature type the mod added ({@code EnumHelper.addCreatureType}),
 * whose mobs share a modern category with others.
 */
public final class SpawnPlaces1122 {
    private SpawnPlaces1122() {}

    /** Whether the class stands on the ground: the placement the modern game's own rules describe (bats and ghasts, "in air", asked for ground too). */
    static boolean onGround(Class<?> cls) {
        var type = EntitySpawnPlacementRegistry.getPlacementForEntity(cls);
        return !type.mcc$hasCustomRule() && type != EntityLiving.SpawnPlacementType.IN_WATER;
    }

    /** The class's placement, asked anew each time: mods register theirs as late as postInit, after the game has collected the placements. */
    static SpawnPlacementType of(Class<?> cls) {
        return new SpawnPlacementType() {
            @Override
            public boolean isSpawnPositionOk(LevelReader level, BlockPos pos, EntityType<?> type) {
                if (onGround(cls)) return SpawnPlacementTypes.ON_GROUND.isSpawnPositionOk(level, pos, type);
                return level instanceof LevelAccessor access && level.getWorldBorder().isWithinBounds(pos)
                        && RuntimeApis1122.placementAllows(EntitySpawnPlacementRegistry.getPlacementForEntity(cls), WorldBridge1122.wrap(access),
                        new legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos(pos.getX(), pos.getY(), pos.getZ()));
            }

            @Override
            public BlockPos adjustSpawnPosition(LevelReader level, BlockPos pos) {
                return onGround(cls) ? SpawnPlacementTypes.ON_GROUND.adjustSpawnPosition(level, pos) : pos;
            }
        };
    }

    // ------------------------------------------------------------------ the caps of added creature types

    /** The creature types a mob is on the spawn lists of. */
    private static final Map<EntityType<?>, Set<EnumCreatureType>> LISTED = new ConcurrentHashMap<>();

    private record Count(long time, int mobs) {}

    /** Counted once a tick, as the old spawner did. */
    private static final Map<ServerLevel, Map<EnumCreatureType, Count>> COUNTS = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** A spawn list of this creature type names the mob. */
    public static void listed(EntityType<?> type, EnumCreatureType creature) {
        LISTED.computeIfAbsent(type, k -> ConcurrentHashMap.newKeySet()).add(creature);
    }

    /** Whether one more may spawn as far as the mod's own creature types go; the game's four types have the modern category's cap. */
    static boolean belowOwnCap(EntityType<?> type, LevelAccessor access) {
        var types = LISTED.get(type);
        if (types == null || !(access instanceof ServerLevel level)) return true;
        for (var creature : types) if (creature.ordinal() <= EnumCreatureType.WATER_CREATURE.ordinal()) return true;
        var state = level.getChunkSource().getLastSpawnState();
        if (state == null) return true;
        for (var creature : types) {
            if (count(level, creature) <= cap(creature.getMaxNumberOfCreature(), state.getSpawnableChunkCount())) return true;
        }
        return false;
    }

    /** WorldEntitySpawner: the number is for the 17x17 chunks around one player. */
    static int cap(int max, int chunks) {
        return max * chunks / 289;
    }

    private static int count(ServerLevel level, EnumCreatureType creature) {
        var counts = COUNTS.computeIfAbsent(level, k -> new ConcurrentHashMap<>());
        long now = level.getGameTime();
        var last = counts.get(creature);
        if (last == null || last.time() != now) {
            last = new Count(now, WorldBridge1122.wrap(level).countEntities(creature, true));
            counts.put(creature, last);
        }
        return last.mobs();
    }
}
