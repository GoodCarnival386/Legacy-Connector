package legacyconnector.vb1_7_3.net.minecraft.block;

import java.util.Random;
import legacyconnector.vb1_7_3.net.minecraft.block.material.Material;
import legacyconnector.vb1_7_3.net.minecraft.util.math.Box;
import legacyconnector.vb1_7_3.net.minecraft.world.BlockView;
import legacyconnector.vb1_7_3.net.minecraft.world.World;

/**
 * Beta 1.7.3 {@code BlockRedstoneWire}: flat, no collision, render type 5, the metadata is its power. The game's own dust is worked by the native block;
 * a mod's block on this class carries power along blocks of its own number, one less each step.
 */
public class RedstoneWireBlock extends Block {
    private static final int DUST_ITEM = 331, REPEATER_OFF = 93, REPEATER_ON = 94;
    /** Which way a repeater's metadata faces, as Beta's direction 0 to 3 (south, west, north, east) of the other end. */
    private static final int[] OPPOSITE = {2, 3, 0, 1};
    private static final int[][] SIDES = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
    /** Off while a wire looks for power: it must not find its own. */
    private boolean wiresProvidePower = true;

    public RedstoneWireBlock(int id, int textureId) {
        super(id, textureId, Material.PISTON_BREAKABLE);
        setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 0.0625F, 1.0F);
    }

    @Override public int getTexture(int side, int meta) { return textureId; }
    @Override public Box getCollisionShape(World world, int x, int y, int z) { return null; }
    @Override public boolean isOpaque() { return false; }
    @Override public boolean isFullCube() { return false; }
    @Override public int getRenderType() { return 5; }
    @Override public int getColorMultiplier(BlockView view, int x, int y, int z) { return 0x800000; }
    @Override public int getDroppedItemId(int meta, Random random) { return DUST_ITEM; }

    @Override
    public boolean canPlaceAt(World world, int x, int y, int z) {
        return world.method_1783(x, y - 1, z);
    }

    @Override
    public void onPlaced(World world, int x, int y, int z) {
        super.onPlaced(world, x, y, z);
        if (world.isRemote || mcc$ofTheGame()) return;
        update(world, x, y, z);
        tellAround(world, x, y, z);
    }

    @Override
    public void onBreak(World world, int x, int y, int z) {
        super.onBreak(world, x, y, z);
        if (world.isRemote || mcc$ofTheGame()) return;
        tellAround(world, x, y, z);
        for (int[] s : SIDES) for (int dy = -1; dy <= 1; dy++) update(world, x + s[0], y + dy, z + s[1]);
    }

    @Override
    public void neighborUpdate(World world, int x, int y, int z, int other) {
        if (mcc$tellGame(world, x, y, z, other) || mcc$ofTheGame() || world.isRemote) return;
        if (canPlaceAt(world, x, y, z)) {
            update(world, x, y, z);
        } else {
            dropStacks(world, x, y, z, world.getBlockMeta(x, y, z));
            world.setBlock(x, y, z, 0);
        }
    }

    private int powerAt(World world, int x, int y, int z) {
        return world.getBlockId(x, y, z) == id ? world.getBlockMeta(x, y, z) : 0;
    }

    private int powerFor(World world, int x, int y, int z) {
        boolean before = wiresProvidePower;
        wiresProvidePower = false;
        try {
            if (world.isEmittingRedstonePower(x, y, z)) return 15;
        } finally {
            wiresProvidePower = before;
        }
        int most = 0;
        boolean covered = world.method_1783(x, y + 1, z);
        for (int[] s : SIDES) {
            int nx = x + s[0], nz = z + s[1];
            most = Math.max(most, powerAt(world, nx, y, nz));
            if (!world.method_1783(nx, y, nz)) most = Math.max(most, powerAt(world, nx, y - 1, nz));
            else if (!covered) most = Math.max(most, powerAt(world, nx, y + 1, nz));
        }
        return Math.max(most - 1, 0);
    }

    /** Sets the power of the wire there and goes on along the wires beside it while something changes. */
    private void update(World world, int x, int y, int z) {
        if (world.getBlockId(x, y, z) != id) return;
        int power = powerFor(world, x, y, z);
        if (power == world.getBlockMeta(x, y, z)) return;
        world.setBlockMetaWithoutNotifyingNeighbors(x, y, z, power);
        for (int[] s : SIDES) for (int dy = -1; dy <= 1; dy++) update(world, x + s[0], y + dy, z + s[1]);
        tellAround(world, x, y, z);
    }

    /** A wire powers the block under it and those beside it, so their neighbours are told as well. */
    private void tellAround(World world, int x, int y, int z) {
        world.notifyNeighbors(x, y, z, id);
        world.notifyNeighbors(x, y - 1, z, id);
        world.notifyNeighbors(x, y + 1, z, id);
        for (int[] s : SIDES) world.notifyNeighbors(x + s[0], y, z + s[1], id);
    }

    @Override
    public boolean canEmitRedstonePower() {
        return mcc$ofTheGame() || wiresProvidePower;
    }

    @Override
    public boolean canTransferPowerInDirection(World world, int x, int y, int z, int side) {
        if (mcc$ofTheGame()) return super.canTransferPowerInDirection(world, x, y, z, side);
        return wiresProvidePower && isEmittingRedstonePowerInDirection(world, x, y, z, side);
    }

    /** Towards the block below always, sideways only where the wire leads to: straight on, or to all sides when it leads nowhere. */
    @Override
    public boolean isEmittingRedstonePowerInDirection(BlockView view, int x, int y, int z, int side) {
        if (mcc$ofTheGame()) return super.isEmittingRedstonePowerInDirection(view, x, y, z, side);
        if (!wiresProvidePower || view.getBlockMeta(x, y, z) == 0) return false;
        if (side == 1) return true;
        boolean w = leads(view, x - 1, y, z, 1), e = leads(view, x + 1, y, z, 3), n = leads(view, x, y, z - 1, 2), s = leads(view, x, y, z + 1, 0);
        if (!view.method_1783(x, y + 1, z)) {
            w |= view.method_1783(x - 1, y, z) && shouldConnectTo(view, x - 1, y + 1, z, -1);
            e |= view.method_1783(x + 1, y, z) && shouldConnectTo(view, x + 1, y + 1, z, -1);
            n |= view.method_1783(x, y, z - 1) && shouldConnectTo(view, x, y + 1, z - 1, -1);
            s |= view.method_1783(x, y, z + 1) && shouldConnectTo(view, x, y + 1, z + 1, -1);
        }
        return switch (side) {
            case 2 -> n && !w && !e || !n && !s && !w && !e;
            case 3 -> s && !w && !e || !n && !s && !w && !e;
            case 4 -> w && !n && !s || !n && !s && !w && !e;
            case 5 -> e && !n && !s || !n && !s && !w && !e;
            default -> false;
        };
    }

    private static boolean leads(BlockView view, int x, int y, int z, int direction) {
        return shouldConnectTo(view, x, y, z, direction) || !view.method_1783(x, y, z) && shouldConnectTo(view, x, y - 1, z, -1);
    }

    /** MCP {@code isPowerProviderOrWire}: whether dust reaches for the block there; a repeater only at its two ends. */
    public static boolean shouldConnectTo(BlockView view, int x, int y, int z, int direction) {
        int there = view.getBlockId(x, y, z);
        if (there <= 0 || there >= BLOCKS.length) return false;
        Block block = BLOCKS[there];
        if (there == 55 || block instanceof RedstoneWireBlock) return true;
        if (there == REPEATER_OFF || there == REPEATER_ON) {
            int facing = view.getBlockMeta(x, y, z) & 3;
            return direction >= 0 && (direction == facing || direction == OPPOSITE[facing]);
        }
        return block != null && block.canEmitRedstonePower();
    }
}
