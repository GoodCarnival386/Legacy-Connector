package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.extensions.IItemStackExtension;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyItemFood;
import org.spongepowered.asm.mixin.Mixin;

/** What a stack feeds asks the item's 1.20.1 methods where a mod hooked them ({@link LegacyItemFood}); NeoForge's default answers the item's method. */
@Mixin(ItemStack.class)
public abstract class ItemStackHookedFoodLegacy1201Mixin implements IItemStackExtension {
    @Override
    public FoodProperties getFoodProperties(LivingEntity entity) {
        ItemStack stack = (ItemStack) (Object) this;
        return LegacyItemFood.ask(stack, stack.getItem().getFoodProperties(stack, entity));
    }
}
