package legacyconnector.v1_7_10.net.minecraft.block;

import legacyconnector.v1_7_10.net.minecraft.block.material.Material;

/** A plain ore block (and the base of mods' ores). */
public class BlockOre extends Block {
    public BlockOre(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    public BlockOre() {
        super(Material.rock);
    }

    /** 1.7.10's Fortune on ores: an ore that drops something other than itself drops up to {@code fortune + 1} times as much. */
    @Override
    public int quantityDroppedWithBonus(int fortune, java.util.Random random) {
        if (fortune > 0 && legacyconnector.v1_7_10.net.minecraft.item.Item.getItemFromBlock(this) != getItemDropped(0, random, fortune)) {
            return quantityDropped(random) * (Math.max(0, random.nextInt(fortune + 2) - 1) + 1);
        }
        return quantityDropped(random);
    }

    private final java.util.Random mcc$rand = new java.util.Random();

    /** The game's ores give experience unless they drop as themselves; a mod's ore gives none of its own accord. */
    @Override
    public int getExpDrop(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int metadata, int fortune) {
        if (mcc$vanilla == null || getItemDropped(metadata, mcc$rand, fortune) == legacyconnector.v1_7_10.net.minecraft.item.Item.getItemFromBlock(this)) return 0;
        if (this == legacyconnector.v1_7_10.net.minecraft.init.Blocks.coal_ore) return mcc$rand.nextInt(3);
        if (this == legacyconnector.v1_7_10.net.minecraft.init.Blocks.diamond_ore || this == legacyconnector.v1_7_10.net.minecraft.init.Blocks.emerald_ore) return 3 + mcc$rand.nextInt(5);
        if (this == legacyconnector.v1_7_10.net.minecraft.init.Blocks.lapis_ore || this == legacyconnector.v1_7_10.net.minecraft.init.Blocks.quartz_ore) return 2 + mcc$rand.nextInt(4);
        return 0;
    }
}
