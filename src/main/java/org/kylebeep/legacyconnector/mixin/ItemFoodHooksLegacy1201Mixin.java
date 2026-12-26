package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import org.kylebeep.legacyconnector.v1_20_1.migrate.FoodMeat1201;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyItemFood;
import org.spongepowered.asm.mixin.Mixin;

/** 1.20.1's {@code Item.isEdible()} and {@code getFoodProperties()}, put back for mods' hooks (E rows). Applied before mods' mixins (priority). */
@Mixin(value = Item.class, priority = 100)
public abstract class ItemFoodHooksLegacy1201Mixin implements LegacyItemFood {
    public boolean isEdible() {
        return FoodMeat1201.ofItem((Item) (Object) this) != null;
    }

    public FoodProperties getFoodProperties() {
        return FoodMeat1201.ofItem((Item) (Object) this);
    }

    @Override
    public boolean legacyconnector$hookedEdible() {
        return this.isEdible();
    }

    @Override
    public FoodProperties legacyconnector$hookedFood() {
        return this.getFoodProperties();
    }
}
