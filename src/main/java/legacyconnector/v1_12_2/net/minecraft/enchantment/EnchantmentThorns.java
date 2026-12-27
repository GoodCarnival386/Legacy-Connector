package legacyconnector.v1_12_2.net.minecraft.enchantment;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;

/** 1.12.2 thorns: a chance (15% per level) to hurt an attacker for 1-4 (or level - 10) damage, wearing the armour. */
public class EnchantmentThorns extends Enchantment {
    public EnchantmentThorns(Enchantment.Rarity rarityIn, EntityEquipmentSlot... slots) {
        super(rarityIn, EnumEnchantmentType.ARMOR_CHEST, slots);
        setName("thorns");
    }

    @Override
    public int getMinEnchantability(int enchantmentLevel) {
        return 10 + 20 * (enchantmentLevel - 1);
    }

    @Override
    public int getMaxEnchantability(int enchantmentLevel) {
        return super.getMinEnchantability(enchantmentLevel) + 50;
    }

    @Override
    public int getMaxLevel() {
        return 3;
    }

    @Override
    public boolean canApply(ItemStack stack) {
        return stack.getItem() instanceof legacyconnector.v1_12_2.net.minecraft.item.ItemArmor || super.canApply(stack);
    }

    @Override
    public void onUserHurt(EntityLivingBase user, Entity attacker, int level) {
        mcc$answer(user, attacker, level);
    }

    /** The game's own thorns answer when a mod asks the enchantments itself ({@code EnchantmentHelper.applyThornEnchantments} in its own attack code). */
    public static void mcc$answer(EntityLivingBase user, Entity attacker, int level) {
        Random random = user.getRNG();
        ItemStack piece = EnchantmentHelper.getEnchantedItem(legacyconnector.v1_12_2.net.minecraft.init.Enchantments.THORNS, user);
        boolean hit = shouldHit(level, random);
        if (hit && attacker != null) {
            attacker.attackEntityFrom(legacyconnector.v1_12_2.net.minecraft.util.DamageSource.causeThornsDamage(user), getDamage(level, random));
        }
        if (!piece.isEmpty()) mcc$damageArmor(piece, hit ? 3 : 1, user);
    }

    /** Forge's rule: armour with rules of its own ({@code ISpecialArmor}) is told the amount, any other piece loses one point. */
    private static void mcc$damageArmor(ItemStack stack, int amount, EntityLivingBase user) {
        int slot = -1, i = 0;
        for (ItemStack worn : user.getArmorInventoryList()) {
            if (worn == stack) {
                slot = i;
                break;
            }
            i++;
        }
        if (slot != -1 && stack.getItem() instanceof legacyconnector.v1_12_2.net.minecraftforge.common.ISpecialArmor armor) {
            armor.damageArmor(user, stack, legacyconnector.v1_12_2.net.minecraft.util.DamageSource.causeThornsDamage(user), amount, slot);
        } else {
            stack.damageItem(1, user);
        }
    }

    public static boolean shouldHit(int level, Random rnd) {
        return level > 0 && rnd.nextFloat() < 0.15F * level;
    }

    public static int getDamage(int level, Random rnd) {
        return level > 10 ? level - 10 : 1 + rnd.nextInt(4);
    }
}
