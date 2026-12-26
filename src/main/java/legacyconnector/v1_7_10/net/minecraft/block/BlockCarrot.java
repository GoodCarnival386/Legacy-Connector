package legacyconnector.v1_7_10.net.minecraft.block;

import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.Item;

/** 1.7.10's carrots: a crop whose seed and crop are both the carrot. */
public class BlockCarrot extends BlockCrops {
    public BlockCarrot(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    public BlockCarrot() {
        super();
    }

    @Override
    protected Item getSeed() {
        return Items.carrot;
    }

    @Override
    protected Item getCrop() {
        return Items.carrot;
    }

    private legacyconnector.v1_7_10.net.minecraft.util.IIcon[] field_149868_a;

    @Override
    public void registerBlockIcons(legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.IIconRegister register) {
        if (mcc$vanilla != null) {
            super.registerBlockIcons(register);
            return;
        }
        field_149868_a = new legacyconnector.v1_7_10.net.minecraft.util.IIcon[4];
        for (int i = 0; i < field_149868_a.length; ++i) field_149868_a[i] = register.registerIcon(getTextureName() + "_stage_" + i);
    }

    /** Four icons for eight ages: 0-1, 2-3, 4-6 and ripe. */
    @Override
    public legacyconnector.v1_7_10.net.minecraft.util.IIcon getIcon(int side, int meta) {
        if (mcc$vanilla != null || blockIndexInTexture >= 0 || field_149868_a == null) return super.getIcon(side, meta);
        return field_149868_a[meta >= 7 ? 3 : (meta == 6 ? 5 : meta) >> 1];
    }
}
