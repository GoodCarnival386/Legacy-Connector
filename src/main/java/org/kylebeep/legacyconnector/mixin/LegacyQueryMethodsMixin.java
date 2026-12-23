package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.kylebeep.legacyconnector.v1_20_1.EnchantmentQueries1201;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Query methods 1.21.1 removed from {@code EnchantmentHelper} (enchantments became data), put back so that 1.20.1 mods' injections into them still have a
 * target ({@code E} rows of {@code forward/1.20.1/mixin-targets.tsv}). Applied before mods' mixins (priority), each answers what vanilla 1.21.1 itself adds
 * nothing to (real enchantments act through their data components); the layer asks them where 1.20.1 did ({@code LegacyQueries1201}).
 */
@Mixin(value = EnchantmentHelper.class, priority = 100)
public abstract class LegacyQueryMethodsMixin {
    /** 1.20.1's {@code EnchantmentHelper.getFireAspect(LivingEntity)}: seconds on fire / 4 a melee hit adds, beyond the enchantments themselves. */
    private static int getFireAspect(LivingEntity entity) {
        return 0;
    }

    /**
     * 1.20.1's {@code EnchantmentHelper.hasAquaAffinity(LivingEntity)}: mining underwater is not slowed. 1.21.1's Aqua Affinity raises the submerged mining
     * speed attribute to 1 (full speed), so that is the answer here.
     */
    private static boolean hasAquaAffinity(LivingEntity entity) {
        AttributeInstance attribute = entity.getAttribute(Attributes.SUBMERGED_MINING_SPEED);
        return attribute != null && attribute.getValue() >= 1.0;
    }

    /** 1.20.1's {@code EnchantmentHelper.getMobLooting(LivingEntity)}: the looting level of a killer ({@code EnchantmentQueries1201} asks these three). */
    private static int getMobLooting(LivingEntity entity) {
        return EnchantmentQueries1201.plainLooting(entity);
    }

    /** 1.20.1's {@code EnchantmentHelper.getSweepingDamageRatio(LivingEntity)}: 1.21.1's attribute of that name. */
    private static float getSweepingDamageRatio(LivingEntity entity) {
        AttributeInstance attribute = entity.getAttribute(Attributes.SWEEPING_DAMAGE_RATIO);
        return attribute == null ? 0.0F : (float) attribute.getValue();
    }

    /** 1.20.1's {@code EnchantmentHelper.getDepthStrider(LivingEntity)}: the level on the entity's armour, asked where water slows it. */
    private static int getDepthStrider(LivingEntity entity) {
        return org.kylebeep.legacyconnector.v1_20_1.migrate.MiddleCompat.getDepthStrider(entity);
    }

    /** 1.20.1's {@code EnchantmentHelper.getSneakingSpeedBonus(LivingEntity)}: what 1.21.1's sneaking speed attribute has beyond its base. */
    private static float getSneakingSpeedBonus(LivingEntity entity) {
        return EnchantmentQueries1201.plainSneaking(entity);
    }
}
