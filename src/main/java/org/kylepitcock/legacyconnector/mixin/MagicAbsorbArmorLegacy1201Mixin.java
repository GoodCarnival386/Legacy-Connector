package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyEnchantmentViews;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** The armour 1.20.1 asked for its protection enchantments ({@code getArmorSlots} in {@code getDamageAfterMagicAbsorb}), where mods add worn items. */
@Mixin(value = LivingEntity.class, priority = 100)
public abstract class MagicAbsorbArmorLegacy1201Mixin {
    @Shadow public abstract Iterable<ItemStack> getArmorSlots();

    private Iterable<ItemStack> lc$legacyArmorSlots() {
        return this.getArmorSlots();
    }

    @WrapOperation(method = "getDamageAfterMagicAbsorb", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getDamageProtection(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;)F"), require = 0)
    private float legacyconnector$hookedArmor(ServerLevel level, LivingEntity entity, DamageSource source, Operation<Float> original) {
        float points = original.call(level, entity, source);
        Iterable<ItemStack> own = this.getArmorSlots();
        Iterable<ItemStack> asked = lc$legacyArmorSlots();
        return asked == own ? points : LegacyEnchantmentViews.armorProtection(level, entity, source, own, asked, points);
    }
}
