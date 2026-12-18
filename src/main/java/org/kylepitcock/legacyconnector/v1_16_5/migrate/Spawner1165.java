package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * 1.16's {@code BaseSpawner} took its level and position from its owner ({@code getLevel()}/{@code getPos()}); 1.17 passes them to every method.
 * Calls on a vanilla spawner find them through NeoForge's {@code getOwner()} (the spawner block entity or the spawner minecart) (forward stage A1).
 */
public final class Spawner1165 {
    private Spawner1165() {}

    /** {@code spawner.getLevel()}: the owner's level, or null for a spawner that has none yet. */
    public static Level level(BaseSpawner spawner) {
        var owner = spawner.getOwner();
        if (owner == null) return null;
        return owner.map(BlockEntity::getLevel, Entity::level);
    }

    /** {@code spawner.getPos()}: the owner's position (a minecart's block position). */
    public static BlockPos pos(BaseSpawner spawner) {
        var owner = spawner.getOwner();
        if (owner == null) return BlockPos.ZERO;
        return owner.map(BlockEntity::getBlockPos, Entity::blockPosition);
    }

    /** {@code spawner.getSpawnerEntity()} (Forge 36): the minecart that carries the spawner, or null. */
    public static Entity spawnerEntity(BaseSpawner spawner) {
        var owner = spawner.getOwner();
        return owner == null ? null : owner.right().orElse(null);
    }

    /** {@code spawner.tick()}: the server or client tick at the owner's place. */
    public static void tick(BaseSpawner spawner) {
        Level level = level(spawner);
        if (level instanceof ServerLevel server) spawner.serverTick(server, pos(spawner));
        else if (level != null) spawner.clientTick(level, pos(spawner));
    }

    /** {@code spawner.load(tag)}. */
    public static void load(BaseSpawner spawner, CompoundTag tag) {
        spawner.load(level(spawner), pos(spawner), tag);
    }

    /** {@code spawner.getOrCreateDisplayEntity()}: null without a level, as 1.21.1 cannot build one there either. */
    public static Entity displayEntity(BaseSpawner spawner) {
        Level level = level(spawner);
        return level == null ? null : spawner.getOrCreateDisplayEntity(level, pos(spawner));
    }

    /** {@code spawner.getEntityId()}: the id of the entity the spawner shows next, or null. */
    public static ResourceLocation entityId(BaseSpawner spawner) {
        SpawnData next = spawner.nextSpawnData;
        if (next == null) return null;
        String id = next.getEntityToSpawn().getString("id");
        return id.isEmpty() ? null : ResourceLocation.tryParse(id);
    }

    /** {@code spawner.setNextSpawnData(data)}: the next entity, without the client event 1.21.1 sends with it (the owner syncs on its next update). */
    public static void setNextSpawnData(BaseSpawner spawner, SpawnData data) {
        spawner.nextSpawnData = data;
        Level level = level(spawner);
        if (level != null) level.sendBlockUpdated(pos(spawner), level.getBlockState(pos(spawner)), level.getBlockState(pos(spawner)), 4);
    }
}
