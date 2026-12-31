package org.kylebeep.legacyconnector.mixin;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.core.UnregisteredItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** {@code ItemStack.OPTIONAL_STREAM_CODEC}: a slot, an entity's item. An item an old mod never registered is sent as nothing ({@link UnregisteredItems}). */
@Mixin(targets = "net.minecraft.world.item.ItemStack$1")
public abstract class ItemStackSentUnregisteredMixin {
    @ModifyVariable(method = "encode(Lnet/minecraft/network/RegistryFriendlyByteBuf;Lnet/minecraft/world/item/ItemStack;)V", at = @At("HEAD"), argsOnly = true, require = 0)
    private ItemStack legacyconnector$nothing(ItemStack stack) {
        return UnregisteredItems.lost(stack) ? ItemStack.EMPTY : stack;
    }
}
