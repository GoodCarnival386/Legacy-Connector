package legacyconnector.v1_7_10.net.minecraft.item;

import legacyconnector.v1_7_10.net.minecraft.block.Block;

/** The item of wool (a block whose metadata is the dye colour). */
public class ItemCloth extends ItemBlock {
    /** The item of a vanilla colored block (wool, carpet, stained clay and glass), as 1.7.10 classed it. */
    public ItemCloth(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info, Block block) {
        super(info, block);
    }

    public ItemCloth(Block block) {
        super(block);
        setMaxDamage(0);
        setHasSubtypes(true);
    }

    @Override
    public int getMetadata(int damage) {
        return damage;
    }

    /** The block's name and the dye's. */
    @Override
    public String getUnlocalizedName(ItemStack stack) {
        if (mcc$vanilla != null || stack == null) return super.getUnlocalizedName(stack);
        return super.getUnlocalizedName() + "." + ItemDye.dyeColorNames[legacyconnector.v1_7_10.net.minecraft.block.BlockColored.func_150032_b(stack.getItemDamage())];
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.util.IIcon getIconFromDamage(int damage) {
        if (mcc$vanilla != null || blockInstance == null) return super.getIconFromDamage(damage);
        return blockInstance.getItemIcon(2, legacyconnector.v1_7_10.net.minecraft.block.BlockColored.func_150032_b(damage));
    }
}
