package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.kylebeep.legacyconnector.core.OldForgeData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Before anything of the class reads its data: see {@link OldForgeData}. */
@Mixin(BlockEntity.class)
public abstract class BlockEntityOldForgeDataMixin {
    @Inject(method = "loadWithComponents", at = @At("HEAD"))
    private void legacyconnector$oldForgeData(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        OldForgeData.adopt(tag, ((BlockEntity) (Object) this)::getPersistentData);
    }
}
