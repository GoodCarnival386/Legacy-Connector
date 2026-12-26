package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.UseOnContext;
import org.kylebeep.legacyconnector.v1_12_2.bridge.ReplacedBlocks1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A vanilla item places the block a 1.12.2 mod registered in the place of the item's own ({@link ReplacedBlocks1122}). */
@Mixin(BlockItem.class)
public abstract class ReplacedBlockItem1122Mixin {
    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$placeReplacement(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        InteractionResult placed = ReplacedBlocks1122.useOn((BlockItem) (Object) this, context);
        if (placed != null) cir.setReturnValue(placed);
    }
}
