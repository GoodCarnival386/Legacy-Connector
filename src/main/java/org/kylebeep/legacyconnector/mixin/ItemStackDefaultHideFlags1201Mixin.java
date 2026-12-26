package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_20_1.migrate.TooltipHideFlags1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Forge 1.16.5 to 1.20.1's {@code getDefaultTooltipHideFlags} of a hosted item ({@link TooltipHideFlags1201}). */
@Mixin(ItemStack.class)
public abstract class ItemStackDefaultHideFlags1201Mixin {
    @Inject(method = "addToTooltip", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$hidePart(DataComponentType<?> part, net.minecraft.world.item.Item.TooltipContext context,
            java.util.function.Consumer<net.minecraft.network.chat.Component> lines, net.minecraft.world.item.TooltipFlag flag, CallbackInfo ci) {
        if (TooltipHideFlags1201.hides((ItemStack) (Object) this, part)) ci.cancel();
    }

    /** The "additional" part held the item's own lines: 1.21.1 leaves them out for a stack with this component. */
    @WrapOperation(method = "getTooltipLines", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;has(Lnet/minecraft/core/component/DataComponentType;)Z"))
    private boolean legacyconnector$hideAdditional(ItemStack stack, DataComponentType<?> type, Operation<Boolean> original) {
        return original.call(stack, type) || type == DataComponents.HIDE_ADDITIONAL_TOOLTIP && TooltipHideFlags1201.hides(stack, TooltipHideFlags1201.ADDITIONAL);
    }
}
