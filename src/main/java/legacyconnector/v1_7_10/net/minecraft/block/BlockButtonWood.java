package legacyconnector.v1_7_10.net.minecraft.block;

/** The wooden button: pressed for 30 ticks and pressed by arrows (1.7.10 {@code BlockButtonWood}; mods subclass it for their own buttons). */
public class BlockButtonWood extends BlockButton {
    public BlockButtonWood(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    public BlockButtonWood() {
        super(true);
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.util.IIcon getIcon(int side, int meta) {
        return mcc$vanilla != null || blockIndexInTexture >= 0 || mcc$ownIcon() != null ? super.getIcon(side, meta) : legacyconnector.v1_7_10.net.minecraft.init.Blocks.planks.getBlockTextureFromSide(1);
    }
}
