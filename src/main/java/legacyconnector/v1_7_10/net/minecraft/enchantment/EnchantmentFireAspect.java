package legacyconnector.v1_7_10.net.minecraft.enchantment;

/** 1.7.10's fire aspect. */
public class EnchantmentFireAspect extends Enchantment {
    protected EnchantmentFireAspect(int id, int weight) {
        super(id, weight, EnumEnchantmentType.weapon);
        setName("fire");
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
        return 2;
    }
}
