package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.List;
import net.minecraft.network.syncher.SyncedDataHolder;
import net.minecraft.network.syncher.SynchedEntityData;
import org.kylebeep.legacyconnector.core.EntityDataGuard;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Entity data that cannot be encoded is not sent ({@link EntityDataGuard}). */
@Mixin(SynchedEntityData.class)
public abstract class SynchedEntityDataGuardMixin {
    @Shadow
    @Final
    private SyncedDataHolder entity;

    @ModifyReturnValue(method = {"packDirty", "getNonDefaultValues"}, at = @At("RETURN"))
    private List<SynchedEntityData.DataValue<?>> legacyconnector$encodable(List<SynchedEntityData.DataValue<?>> values) {
        return EntityDataGuard.filter(entity, values);
    }
}
