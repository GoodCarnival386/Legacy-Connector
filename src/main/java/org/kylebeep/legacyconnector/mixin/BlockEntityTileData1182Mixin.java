package org.kylebeep.legacyconnector.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Forge's {@code getTileData()} of every block entity up to 1.18.2, for a mod's own interface that declares it and leaves the answer to the game's class
 * (Mantle's retextured blocks: the client stopped with an AbstractMethodError). Calls on a block entity itself are renamed by the loader.
 */
@Mixin(BlockEntity.class)
public abstract class BlockEntityTileData1182Mixin {
    public CompoundTag getTileData() {
        return ((BlockEntity) (Object) this).getPersistentData();
    }
}
