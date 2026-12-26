package legacyconnector.v1_7_10.net.minecraft.block;

/** The second log block (acacia, dark oak): a {@link BlockLog} like in 1.7.10, so wood checks ({@code isWood}, {@code canSustainLeaves}) and casts of mods work. */
public class BlockNewLog extends BlockLog {
    public BlockNewLog(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    public BlockNewLog() {
        super();
    }

    public static final String[] field_150169_M = {"acacia", "big_oak"};

    @Override
    public void registerBlockIcons(legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.IIconRegister register) {
        if (mcc$vanilla != null) {
            super.registerBlockIcons(register);
            return;
        }
        field_150167_a = new legacyconnector.v1_7_10.net.minecraft.util.IIcon[field_150169_M.length];
        field_150166_b = new legacyconnector.v1_7_10.net.minecraft.util.IIcon[field_150169_M.length];
        for (int i = 0; i < field_150169_M.length; ++i) {
            field_150167_a[i] = register.registerIcon(getTextureName() + "_" + field_150169_M[i]);
            field_150166_b[i] = register.registerIcon(getTextureName() + "_" + field_150169_M[i] + "_top");
        }
    }

    @Override
    public void getSubBlocks(legacyconnector.v1_7_10.net.minecraft.item.Item item, legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs tab, java.util.List list) {
        if (mcc$vanilla != null) super.getSubBlocks(item, tab, list);
        else for (int meta = 0; meta < 2; ++meta) list.add(new legacyconnector.v1_7_10.net.minecraft.item.ItemStack(item, 1, meta));
    }
}
