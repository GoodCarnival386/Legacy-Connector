package legacyconnector.v1_7_10.net.minecraft.enchantment;

/** 1.7.10's looting, fortune and luck of the sea, by the type given. */
public class EnchantmentLootBonus extends Enchantment {
    protected EnchantmentLootBonus(int id, int weight, EnumEnchantmentType type) {
        super(id, weight, type);
        setName(type == EnumEnchantmentType.digger ? "lootBonusDigger" : type == EnumEnchantmentType.fishing_rod ? "lootBonusFishing" : "lootBonus");
    }

    @Override
    public int getMinEnchantability(int level) {
        return 15 + (level - 1) * 9;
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
    public boolean canApplyTogether(Enchantment other) {
        return super.canApplyTogether(other) && other.effectId != silkTouch.effectId;
    }
}
