package legacyconnector.v1_7_10.net.minecraft.block;

/**
 * Generated shell of the 1.7.10 class {@code net.minecraft.block.BlockPistonMoving}: correct type hierarchy for {@code instanceof} checks and
 * subclassing, legacy constructors, inherited default behaviour. Vanilla-specific logic is not ported yet.
 * Regenerate with tools/gen_vanilla_shims.py; replace with a hand-written class to add behaviour.
 */
public class BlockPistonMoving extends legacyconnector.v1_7_10.net.minecraft.block.BlockContainer {
    public BlockPistonMoving(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    protected BlockPistonMoving(legacyconnector.v1_7_10.net.minecraft.block.material.Material material) {
        super(material);
        setHardness(-1.0F);
    }

    public BlockPistonMoving() {
        this(legacyconnector.v1_7_10.net.minecraft.block.material.Material.piston);
    }

    /**
     * {@code func_149964_a}: the collision box of {@code block} (the block being pushed) at {@code x, y, z}, shortened by the push {@code progress}
     * (0 to 1) along {@code direction}; null for air or for another moving piston.
     */
    public legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB func_149964_a(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, Block block,
            float progress, int direction) {
        if (block == null || block == this || block == legacyconnector.v1_7_10.net.minecraft.init.Blocks.air) return null;
        legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB box = block.getCollisionBoundingBoxFromPool(world, x, y, z);
        if (box == null) return null;
        int[] dx = legacyconnector.v1_7_10.net.minecraft.util.Facing.offsetsXForSide;
        int[] dy = legacyconnector.v1_7_10.net.minecraft.util.Facing.offsetsYForSide;
        int[] dz = legacyconnector.v1_7_10.net.minecraft.util.Facing.offsetsZForSide;
        if (dx[direction] < 0) box.minX -= (double) ((float) dx[direction] * progress); else box.maxX -= (double) ((float) dx[direction] * progress);
        if (dy[direction] < 0) box.minY -= (double) ((float) dy[direction] * progress); else box.maxY -= (double) ((float) dy[direction] * progress);
        if (dz[direction] < 0) box.minZ -= (double) ((float) dz[direction] * progress); else box.maxZ -= (double) ((float) dz[direction] * progress);
        return box;
    }

    /** The moving-piston tile entity carrying {@code block} with {@code meta} towards {@code orientation}. */
    public static legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity getTileEntity(Block block, int meta, int orientation, boolean extending,
            boolean renderHead) {
        return new legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityPiston(block, meta, orientation, extending, renderHead);
    }

    private static legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityPiston mcc$moving(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        return world.getTileEntity(x, y, z) instanceof legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityPiston piston ? piston : null;
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity createNewTileEntity(legacyconnector.v1_7_10.net.minecraft.world.World world, int meta) {
        return mcc$vanilla != null ? super.createNewTileEntity(world, meta) : null;
    }

    /** The block it carries is set down before it goes. */
    @Override
    public void breakBlock(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, Block block, int meta) {
        var moving = mcc$vanilla != null ? null : mcc$moving(world, x, y, z);
        if (moving != null) moving.clearPistonTileEntity();
        else super.breakBlock(world, x, y, z, block, meta);
    }

    @Override
    public boolean canPlaceBlockAt(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z) {
        return mcc$vanilla != null && super.canPlaceBlockAt(world, x, y, z);
    }

    @Override
    public boolean canPlaceBlockOnSide(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, int side) {
        return mcc$vanilla != null && super.canPlaceBlockOnSide(world, x, y, z, side);
    }

    @Override
    public int getRenderType() {
        return mcc$vanilla != null ? super.getRenderType() : -1;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    /** One that carries nothing goes away at a click. */
    @Override
    public boolean onBlockActivated(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player,
            int side, float hitX, float hitY, float hitZ) {
        if (mcc$vanilla != null) return super.onBlockActivated(world, x, y, z, player, side, hitX, hitY, hitZ);
        if (world.isRemote || world.getTileEntity(x, y, z) != null) return false;
        world.setBlockToAir(x, y, z);
        return true;
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.item.Item getItemDropped(int meta, java.util.Random random, int fortune) {
        return mcc$vanilla != null ? super.getItemDropped(meta, random, fortune) : null;
    }

    /** What the block it carries drops. */
    @Override
    public java.util.ArrayList<legacyconnector.v1_7_10.net.minecraft.item.ItemStack> getDrops(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, int metadata, int fortune) {
        if (mcc$vanilla != null) return super.getDrops(world, x, y, z, metadata, fortune);
        var moving = mcc$moving(world, x, y, z);
        return moving == null ? new java.util.ArrayList<>() : moving.getStoredBlockID().getDrops(world, x, y, z, moving.getBlockMetadata(), 0);
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB getCollisionBoundingBoxFromPool(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z) {
        if (mcc$vanilla != null) return super.getCollisionBoundingBoxFromPool(world, x, y, z);
        var moving = mcc$moving(world, x, y, z);
        if (moving == null) return null;
        float progress = moving.func_145860_a(0.0F);
        return func_149964_a(world, x, y, z, moving.getStoredBlockID(), moving.isExtending() ? 1.0F - progress : progress, moving.getPistonOrientation());
    }
}
