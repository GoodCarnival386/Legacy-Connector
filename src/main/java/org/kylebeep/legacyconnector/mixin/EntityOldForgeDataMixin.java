package org.kylebeep.legacyconnector.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import org.kylebeep.legacyconnector.core.OldForgeData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Before anything of the class reads its data: see {@link OldForgeData}. */
@Mixin(Entity.class)
public abstract class EntityOldForgeDataMixin {
    @Inject(method = "load", at = @At("HEAD"))
    private void legacyconnector$oldForgeData(CompoundTag tag, CallbackInfo ci) {
        OldForgeData.adopt(tag, ((Entity) (Object) this)::getPersistentData);
    }
}
