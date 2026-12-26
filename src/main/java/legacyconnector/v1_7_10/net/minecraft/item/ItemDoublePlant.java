package legacyconnector.v1_7_10.net.minecraft.item;

import legacyconnector.v1_7_10.net.minecraft.block.Block;

/** The item of two-block plants (1.7.10 class: sunflower, lilac, tall grass, large fern, rose bush, peony), named per subtype. */
public class ItemDoublePlant extends ItemMultiTexture {
    public ItemDoublePlant(Block block, Block iconBlock, String[] names) {
        super(block, iconBlock, names);
    }

    /** The vanilla double plant's item. */
    public ItemDoublePlant(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info, Block block, String[] names) {
        super(info, block, names);
    }

    /** Tall grass and fern are drawn in the green of the grass. */
    @Override
    public int getColorFromItemStack(ItemStack stack, int pass) {
        int type = legacyconnector.v1_7_10.net.minecraft.block.BlockDoublePlant.func_149890_d(stack.getItemDamage());
        return type == 2 || type == 3 ? legacyconnector.v1_7_10.net.minecraft.world.ColorizerGrass.getGrassColor(0.5D, 1.0D) : super.getColorFromItemStack(stack, pass);
    }

    /** The sunflower's face, or the upper half of the plant. */
    @Override
    public legacyconnector.v1_7_10.net.minecraft.util.IIcon getIconFromDamage(int damage) {
        if (mcc$vanilla != null || !(field_150941_b instanceof legacyconnector.v1_7_10.net.minecraft.block.BlockDoublePlant plant)) return super.getIconFromDamage(damage);
        return legacyconnector.v1_7_10.net.minecraft.block.BlockDoublePlant.func_149890_d(damage) == 0 ? plant.mcc$sunflowerIcon(0) : plant.func_149888_a(true, damage);
    }
}
