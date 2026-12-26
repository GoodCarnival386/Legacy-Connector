package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyFood1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Forge 1.20.1's {@code FoodData.eat(Item, ItemStack, LivingEntity)}, put back ({@code E} row of {@code forward/1.20.1/mixin-targets.tsv}) so a mod's
 * injection into it has a target; {@code Player.eat} calls it ({@link PlayerEatLegacy1201Mixin}). Applied before the mods' mixins (priority 100).
 *
 * <p>Up to 1.20.1 every food was added by {@code eat(int, float)}; 1.21.1 calls it for cake only and adds a food component past it, so a mod's injection
 * there still applied but no longer ran for an eaten item. A pack with such an injection gets the old way back.
 */
@Mixin(value = FoodData.class, priority = 100)
public abstract class FoodDataEatLegacy1201Mixin implements LegacyFood1201.Eats {
    @Override
    public void eat(Item item, ItemStack stack, LivingEntity entity) {
        LegacyFood1201.eatBody((FoodData) (Object) this, stack, entity);
    }

    @WrapOperation(method = "eat(Lnet/minecraft/world/food/FoodProperties;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/food/FoodData;add(IF)V"), require = 0)
    private void legacyconnector$foodThroughEat(FoodData data, int food, float saturation, Operation<Void> original) {
        if (food > 0 && LegacyFood1201.eatHooked()) data.eat(food, LegacyFood1201.modifier(food, saturation));
        else original.call(data, food, saturation);
    }
}
