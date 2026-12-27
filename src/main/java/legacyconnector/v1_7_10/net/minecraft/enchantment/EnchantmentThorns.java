package legacyconnector.v1_7_10.net.minecraft.enchantment;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.item.ItemArmor;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.util.DamageSource;

/** 1.7.10's thorns: a chance (15% per level) to hurt an attacker for 1 to 4 (or level - 10), at the cost of the armour. */
public class EnchantmentThorns extends Enchantment {
    public EnchantmentThorns(int id, int weight) {
        super(id, weight, EnumEnchantmentType.armor_torso);
        setName("thorns");
    }

    @Override
    public int getMinEnchantability(int level) {
        return 10 + 20 * (level - 1);
    }

    @Override
    public int getMaxEnchantability(int level) {
        return super.getMinEnchantability(level) + 50;
    }

    @Override
    public int getMaxLevel() {
        return 3;
    }

    @Override
    public boolean canApply(ItemStack stack) {
        return stack.getItem() instanceof ItemArmor || super.canApply(stack);
    }

    @Override
    public void func_151367_b(EntityLivingBase user, Entity attacker, int level) {
        mcc$answer(user, attacker, level);
    }

    /** The game's own thorns answer when a mod asks the enchantments itself ({@code EnchantmentHelper.func_151384_a} in its own attack code). */
    static void mcc$answer(EntityLivingBase user, Entity attacker, int level) {
        Random random = user.getRNG();
        ItemStack piece = EnchantmentHelper.func_92099_a(Enchantment.thorns, user);
        if (func_92094_a(level, random)) {
            if (attacker != null) {
                attacker.attackEntityFrom(DamageSource.causeThornsDamage(user), func_92095_b(level, random));
                attacker.playSound("damage.thorns", 0.5F, 1.0F);
            }
            if (piece != null) piece.damageItem(3, user);
        } else if (piece != null) {
            piece.damageItem(1, user);
        }
    }

    /** Whether a hit against a wearer with this level is reflected. */
    public static boolean func_92094_a(int level, Random random) {
        return level > 0 && random.nextFloat() < 0.15F * level;
    }

    /** The damage of a reflected hit. */
    public static int func_92095_b(int level, Random random) {
        return level > 10 ? level - 10 : 1 + random.nextInt(4);
    }
}
