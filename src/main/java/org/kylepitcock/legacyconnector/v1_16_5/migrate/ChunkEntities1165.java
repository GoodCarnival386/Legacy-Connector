package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.util.ClassInstanceMultiMap;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;

/**
 * 1.16's {@code Chunk.getEntityLists()} (Mojang: {@code getEntitySections}): a chunk kept its entities in sixteen per-section maps. 1.17 moved
 * entities out of chunks into the level's entity storage, so the maps are built from the level's entities whose position is in the chunk, each in the
 * section of its block y (section y 0 to 15, 1.16's height, as {@code LevelChunks1165.sections} hands out chunk sections). The maps are a snapshot:
 * 1.16 mods read them (render and light hooks iterate a section's entities); adding to one does not add an entity to the level.
 */
public final class ChunkEntities1165 {
    private ChunkEntities1165() {}

    @SuppressWarnings("unchecked")
    public static ClassInstanceMultiMap<Entity>[] entitySections(LevelChunk chunk) {
        ClassInstanceMultiMap<Entity>[] out = new ClassInstanceMultiMap[16];
        for (int i = 0; i < out.length; i++) out[i] = new ClassInstanceMultiMap<>(Entity.class);
        Level level = chunk.getLevel();
        if (level == null) return out;
        ChunkPos pos = chunk.getPos();
        AABB box = new AABB(pos.getMinBlockX(), level.getMinBuildHeight(), pos.getMinBlockZ(), pos.getMaxBlockX() + 1, level.getMaxBuildHeight(),
                pos.getMaxBlockZ() + 1);
        for (Entity e : level.getEntities((Entity) null, box, e -> e.chunkPosition().equals(pos))) {
            int sectionY = Mth.floor(e.getY()) >> 4;
            if (sectionY >= 0 && sectionY < out.length) out[sectionY].add(e);
        }
        return out;
    }
}
