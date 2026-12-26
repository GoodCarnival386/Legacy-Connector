package legacyconnector.v1_7_10.net.minecraft.block;

/** 1.7.10's repeater: metadata bits 2-3 the delay, locked by another diode at its side. The game's own answers for the modern block. */
public class BlockRedstoneRepeater extends legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneDiode {
    public BlockRedstoneRepeater(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    protected BlockRedstoneRepeater(legacyconnector.v1_7_10.net.minecraft.block.material.Material material) {
        super(material);
    }

    protected BlockRedstoneRepeater(boolean p0) {
        super(p0);
    }

    /** How far the movable torch sits from the centre for each delay setting. */
    public static final double[] repeaterTorchOffset = {-0.0625D, 0.0625D, 0.1875D, 0.3125D};
    public static final int[] repeaterState = {1, 2, 3, 4};

    /** The next delay (metadata bits 2-3). */
    @Override
    public boolean onBlockActivated(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player, int side,
            float hitX, float hitY, float hitZ) {
        if (mcc$vanilla != null) return super.onBlockActivated(world, x, y, z, player, side, hitX, hitY, hitZ);
        int meta = world.getBlockMetadata(x, y, z);
        world.setBlockMetadataWithNotify(x, y, z, ((meta & 12) >> 2) + 1 << 2 & 12 | meta & 3, 3);
        return true;
    }

    @Override
    protected int func_149901_b(int meta) {
        return repeaterState[(meta & 12) >> 2] * 2;
    }

    @Override
    protected BlockRedstoneDiode getBlockPowered() {
        return legacyconnector.v1_7_10.net.minecraft.init.Blocks.powered_repeater;
    }

    @Override
    protected BlockRedstoneDiode getBlockUnpowered() {
        return legacyconnector.v1_7_10.net.minecraft.init.Blocks.unpowered_repeater;
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.item.Item getItemDropped(int meta, java.util.Random random, int fortune) {
        return mcc$vanilla != null ? super.getItemDropped(meta, random, fortune) : legacyconnector.v1_7_10.net.minecraft.init.Items.repeater;
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.item.Item getItem(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z) {
        return mcc$vanilla != null ? super.getItem(world, x, y, z) : legacyconnector.v1_7_10.net.minecraft.init.Items.repeater;
    }

    /** Whether a powered repeater or comparator facing into the side locks this repeater. */
    @Override
    public boolean func_149910_g(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z, int meta) {
        return func_149902_h(world, x, y, z, meta) > 0;
    }

    @Override
    protected boolean func_149908_a(Block block) {
        return isRedstoneRepeaterBlockID(block);
    }

    @Override
    public void breakBlock(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, Block block, int meta) {
        super.breakBlock(world, x, y, z, block, meta);
        if (mcc$vanilla == null) func_149911_e(world, x, y, z);
    }

    /** Red dust over one of the two torches of a powered repeater. */
    @Override
    public void randomDisplayTick(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, java.util.Random random) {
        if (mcc$vanilla != null) {
            super.randomDisplayTick(world, x, y, z, random); // the game's own block shows its own
            return;
        }
        if (!isRepeaterPowered) return;
        int meta = world.getBlockMetadata(x, y, z);
        int dir = getDirection(meta);
        double px = x + 0.5F + (random.nextFloat() - 0.5F) * 0.2D;
        double py = y + 0.4F + (random.nextFloat() - 0.5F) * 0.2D;
        double pz = z + 0.5F + (random.nextFloat() - 0.5F) * 0.2D;
        // the fixed torch, or the one that moves with the delay
        double off = random.nextInt(2) == 0 ? -0.3125D : repeaterTorchOffset[(meta & 12) >> 2];
        switch (dir) {
            case 0 -> pz += off;
            case 1 -> px -= off;
            case 2 -> pz -= off;
            case 3 -> px += off;
            default -> { }
        }
        world.spawnParticle("reddust", px, py, pz, 0.0D, 0.0D, 0.0D);
    }
}
