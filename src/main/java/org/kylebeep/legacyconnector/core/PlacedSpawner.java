package org.kylebeep.legacyconnector.core;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * The monster spawner an old mod puts into the world. Up to 1.12.2 it started with a pig (1.4.7: the tile entity's mob is "Pig"; 1.6.4 to 1.8:
 * MobSpawnerBaseLogic's; 1.11.2 and 1.12.2: new spawn data is {@code {id:"minecraft:pig"}}): shown turning in the cage and spawned until something else
 * was set. 1.21.1's starts empty. Only spawners that old code places get the pig; the ones of players and of today's game stay empty.
 */
public final class PlacedSpawner {
    private PlacedSpawner() {}

    /** Whether writing {@code state} over {@code before} makes a new spawner. */
    public static boolean made(BlockState before, BlockState state) {
        return state.is(Blocks.SPAWNER) && !before.is(Blocks.SPAWNER);
    }

    public static void pig(BlockGetter level, BlockPos pos) {
        var there = level.getBlockEntity(pos);
        if (there == null && level instanceof ChunkAccess chunk && chunk.getBlockState(pos).is(Blocks.SPAWNER)) {
            // a chunk that is being generated only notes that one is due
            there = new SpawnerBlockEntity(pos.immutable(), chunk.getBlockState(pos));
            chunk.setBlockEntity(there);
        }
        if (!(there instanceof SpawnerBlockEntity spawner) || spawner.getSpawner().nextSpawnData != null) return;
        var pig = new CompoundTag();
        pig.putString("id", "minecraft:pig");
        spawner.getSpawner().nextSpawnData = new SpawnData(pig, Optional.empty(), Optional.empty());
        spawner.setChanged();
    }
}
