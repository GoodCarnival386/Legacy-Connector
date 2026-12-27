package org.kylebeep.legacyconnector.mixin;

import net.minecraft.network.syncher.SynchedEntityData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * An entity's value may start as null, as it could until 1.19.2, which kept no default to compare with: 1.13.2's Scarecrows defines its type as null and sets
 * it in the constructor that places the entity. 1.21.1 asks {@code initialValue.equals(value)} for every entity it starts to track, which threw.
 */
@Mixin(SynchedEntityData.DataItem.class)
public abstract class SynchedEntityDataNullDefaultMixin {
    @Shadow
    @Final
    private Object initialValue;
    @Shadow
    Object value;

    @Inject(method = "isSetToDefault", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$nullDefault(CallbackInfoReturnable<Boolean> cir) {
        if (this.initialValue == null) cir.setReturnValue(this.value == null);
    }
}
