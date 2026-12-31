package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.item.ItemEntity;
import org.kylebeep.legacyconnector.core.ModsWater;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** An item fell through a 1.7.10 mod's water as through air (EntityItem.onUpdate asks for lava only). */
@Mixin(ItemEntity.class)
public abstract class ItemModsWater1710Mixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;isInWater()Z"))
    private boolean legacyconnector$sinks(ItemEntity item, Operation<Boolean> original) {
        return original.call(item) && !ModsWater.only(item);
    }
}
