package org.kylebeep.legacyconnector.fabric.v1_20_1;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * Cardinal Components 3 to 5 had static {@code ComponentProvider.fromEntity(..)} and its siblings; 6 dropped them, since its mixins make the object itself a
 * provider. The answer is typed Object (the runtime does not compile against the library); the verifier takes it where the interface is expected.
 */
public final class ComponentProviders {
    private ComponentProviders() {}

    public static Object fromEntity(Entity entity) {
        return entity;
    }

    public static Object fromBlockEntity(BlockEntity blockEntity) {
        return blockEntity;
    }

    public static Object fromChunk(ChunkAccess chunk) {
        return chunk;
    }

    public static Object fromWorld(Level level) {
        return level;
    }
}
