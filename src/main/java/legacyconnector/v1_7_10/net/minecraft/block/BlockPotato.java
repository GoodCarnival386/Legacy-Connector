package legacyconnector.v1_7_10.net.minecraft.block;

import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.Item;

/** 1.7.10's potatoes: a crop whose seed and crop are both the potato; a ripe one sometimes drops a poisonous potato. */
public class BlockPotato extends BlockCrops {
    public BlockPotato(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    public BlockPotato() {
        super();
    }

    @Override
    protected Item getSeed() {
        return Items.potato;
    }

    @Override
    protected Item getCrop() {
        return Items.potato;
    }

    @Override
    public java.util.ArrayList<legacyconnector.v1_7_10.net.minecraft.item.ItemStack> getDrops(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, int metadata, int fortune) {
        var drops = super.getDrops(world, x, y, z, metadata, fortune);
        if (mcc$vanilla == null && metadata >= 7 && world.rand.nextInt(50) == 0) drops.add(new legacyconnector.v1_7_10.net.minecraft.item.ItemStack(Items.poisonous_potato));
        return drops;
    }

    private legacyconnector.v1_7_10.net.minecraft.util.IIcon[] field_149869_a;

    @Override
    public void registerBlockIcons(legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.IIconRegister register) {
        if (mcc$vanilla != null) {
            super.registerBlockIcons(register);
            return;
        }
        field_149869_a = new legacyconnector.v1_7_10.net.minecraft.util.IIcon[4];
        for (int i = 0; i < field_149869_a.length; ++i) field_149869_a[i] = register.registerIcon(getTextureName() + "_stage_" + i);
    }

    /** Four icons for eight ages: 0-1, 2-3, 4-6 and ripe. */
    @Override
    public legacyconnector.v1_7_10.net.minecraft.util.IIcon getIcon(int side, int meta) {
        if (mcc$vanilla != null || blockIndexInTexture >= 0 || field_149869_a == null) return super.getIcon(side, meta);
        return field_149869_a[meta >= 7 ? 3 : (meta == 6 ? 5 : meta) >> 1];
    }
}
