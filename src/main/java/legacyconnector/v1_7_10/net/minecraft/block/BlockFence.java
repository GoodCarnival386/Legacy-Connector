package legacyconnector.v1_7_10.net.minecraft.block;

import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess;

/** A fence: connects to other fences, fence gates and solid blocks. Mods subclass it for their own fences and walls. */
public class BlockFence extends Block {
    public BlockFence(org.kylepitcock.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    protected BlockFence(Material material) {
        super(material);
    }

    /** The texture the constructor named (1.7.10's {@code field_149827_a}), registered as the fence's icon. */
    private String field_149827_a;

    /** 1.7.10: a fence of {@code texture} (a mod's own fences name their planks or bricks here), in the decorations tab. */
    public BlockFence(String texture, Material material) {
        this(material);
        this.field_149827_a = texture;
        setCreativeTab(legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs.tabDecorations);
    }

    /**
     * 1.7.10 registered the constructor's texture; without it a mod fence that keeps this method (Alfheim's dreamwood, Eternal Frost's
     * snowbark, HEE's ravaged brick fences) had no icon and was drawn with the neutral planks and a missing-texture post.
     */
    @Override
    public void registerBlockIcons(legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.IIconRegister register) {
        if (mcc$vanilla == null && field_149827_a != null) {
            this.blockIcon = register.registerIcon(field_149827_a);
            return;
        }
        super.registerBlockIcons(register);
    }

    public boolean canConnectFenceTo(IBlockAccess world, int x, int y, int z) {
        Block other = world.getBlock(x, y, z);
        return other instanceof BlockFence || other.isOpaqueCube();
    }

    public static boolean func_149825_a(Block block) {
        return block instanceof BlockFence;
    }

    /** Whether the block is a fence (pressure plates and landmines may stand on fences). */
    public static boolean isFence(Block block) {
        return block instanceof BlockFence;
    }
}
