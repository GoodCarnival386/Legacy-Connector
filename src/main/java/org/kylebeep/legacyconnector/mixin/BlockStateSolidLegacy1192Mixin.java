package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.level.block.state.BlockBehaviour;
import org.kylebeep.legacyconnector.v1_19_2.migrate.Materials1192;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A state a mod gave another material ({@code Materials1192.setStateMaterial}) is solid as that one is. 1.21.1 can say it for all states of a properties object only. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateSolidLegacy1192Mixin {
    @Inject(method = "calculateSolid()Z", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$materialOfState(CallbackInfoReturnable<Boolean> cir) {
        Boolean set = Materials1192.setSolid((BlockBehaviour.BlockStateBase) (Object) this);
        if (set != null) cir.setReturnValue(set);
    }
}
