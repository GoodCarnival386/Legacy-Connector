package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_20_1.migrate.MissingEggs1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The middle click on a mob whose mod gave it no egg gives nothing, as in the mod's version ({@link MissingEggs1201#listed}). */
@Mixin(Mob.class)
public abstract class MobPickMissingEgg1201Mixin {
    @Inject(method = "getPickResult", at = @At("RETURN"), cancellable = true)
    private void legacyconnector$noMadeEgg(CallbackInfoReturnable<ItemStack> cir) {
        ItemStack picked = cir.getReturnValue();
        if (picked != null && MissingEggs1201.listed(picked) == null) cir.setReturnValue(null);
    }
}
