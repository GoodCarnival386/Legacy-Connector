package legacyconnector.vb1_7_3.net.minecraft.block;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import legacyconnector.vb1_7_3.net.minecraft.block.material.Material;
import legacyconnector.vb1_7_3.net.minecraft.util.math.Box;
import legacyconnector.vb1_7_3.net.minecraft.world.BlockView;
import legacyconnector.vb1_7_3.net.minecraft.world.World;

/**
 * Beta 1.7.3 {@code BlockRail}: flat, no collision, render type 9. Metadata 0-1 straight (north-south, east-west), 2-5 rising (east, west, north,
 * south), 6-9 curves; a rail that is always straight keeps bit 8 for its state. As in Beta only the game's own three ids count as rails a track
 * connects to.
 */
public class RailBlock extends Block {
    private static final int GOLDEN = 27, DETECTOR = 28, PLAIN = 66;
    private final boolean alwaysStraight;

    protected RailBlock(int id, int textureId, boolean alwaysStraight) {
        super(id, textureId, Material.PISTON_BREAKABLE);
        this.alwaysStraight = alwaysStraight;
        setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 0.125F, 1.0F);
    }

    public static final boolean isRail(World world, int x, int y, int z) {
        return isRail(world.getBlockId(x, y, z));
    }

    public static final boolean isRail(int id) {
        return id == PLAIN || id == GOLDEN || id == DETECTOR;
    }

    /** The views of the game's own rails are made without a constructor: their ids say it. */
    public boolean isAlwaysStraight() {
        return alwaysStraight || id == GOLDEN || id == DETECTOR;
    }

    @Override public Box getCollisionShape(World world, int x, int y, int z) { return null; }
    @Override public boolean isOpaque() { return false; }
    @Override public boolean isFullCube() { return false; }
    @Override public int getRenderType() { return 9; }
    @Override public int getDroppedItemCount(Random random) { return 1; }
    @Override public int getPistonBehavior() { return 0; }

    @Override
    public void updateBoundingBox(BlockView world, int x, int y, int z) {
        int meta = world.getBlockMeta(x, y, z);
        setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, meta >= 2 && meta <= 5 ? 0.625F : 0.125F, 1.0F);
    }

    /** The curve is the cell above in the sheet; an unpowered powered rail as well. */
    @Override
    public int getTexture(int side, int meta) {
        boolean above = isAlwaysStraight() ? id == GOLDEN && (meta & 8) == 0 : meta >= 6;
        return above ? textureId - 16 : textureId;
    }

    @Override
    public boolean canPlaceAt(World world, int x, int y, int z) {
        return world.method_1783(x, y - 1, z);
    }

    @Override
    public void onPlaced(World world, int x, int y, int z) {
        if (!world.isRemote && !mcc$ofTheGame()) updateShape(world, x, y, z, true);
    }

    @Override
    public void neighborUpdate(World world, int x, int y, int z, int other) {
        if (mcc$tellGame(world, x, y, z, other) || mcc$ofTheGame() || world.isRemote) return;
        int meta = world.getBlockMeta(x, y, z), shape = isAlwaysStraight() ? meta & 7 : meta;
        boolean unsupported = !world.method_1783(x, y - 1, z)
                || shape == 2 && !world.method_1783(x + 1, y, z) || shape == 3 && !world.method_1783(x - 1, y, z)
                || shape == 4 && !world.method_1783(x, y, z - 1) || shape == 5 && !world.method_1783(x, y, z + 1);
        if (unsupported) {
            dropStacks(world, x, y, z, meta);
            world.setBlock(x, y, z, 0);
        } else if (!isAlwaysStraight() && other > 0 && other < BLOCKS.length && BLOCKS[other] != null && BLOCKS[other].canEmitRedstonePower()
                && new Track(world, x, y, z).neighbours() == 3) {
            updateShape(world, x, y, z, false);
        }
    }

    private void updateShape(World world, int x, int y, int z, boolean always) {
        new Track(world, x, y, z).place(world.isEmittingRedstonePower(x, y, z), always);
    }

    /** Beta's {@code RailLogic}: one track and the up to two places its ends lead to. */
    private static final class Track {
        private final World world;
        private final int x, y, z;
        private final boolean straight;
        private final List<int[]> ends = new ArrayList<>();

        Track(World world, int x, int y, int z) {
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            int id = world.getBlockId(x, y, z);
            this.straight = id > 0 && id < BLOCKS.length && BLOCKS[id] instanceof RailBlock rail ? rail.isAlwaysStraight() : id == GOLDEN || id == DETECTOR;
            int meta = world.getBlockMeta(x, y, z);
            setEnds(straight ? meta & 7 : meta);
        }

        private void setEnds(int shape) {
            ends.clear();
            switch (shape) {
                case 0 -> { end(0, 0, -1); end(0, 0, 1); }
                case 1 -> { end(-1, 0, 0); end(1, 0, 0); }
                case 2 -> { end(-1, 0, 0); end(1, 1, 0); }
                case 3 -> { end(-1, 1, 0); end(1, 0, 0); }
                case 4 -> { end(0, 1, -1); end(0, 0, 1); }
                case 5 -> { end(0, 0, -1); end(0, 1, 1); }
                case 6 -> { end(1, 0, 0); end(0, 0, 1); }
                case 7 -> { end(-1, 0, 0); end(0, 0, 1); }
                case 8 -> { end(-1, 0, 0); end(0, 0, -1); }
                case 9 -> { end(1, 0, 0); end(0, 0, -1); }
                default -> { }
            }
        }

        private void end(int dx, int dy, int dz) {
            ends.add(new int[] {x + dx, y + dy, z + dz});
        }

        /** The track at a place, or the one a block above or below it. */
        private Track at(int px, int py, int pz) {
            for (int dy : new int[] {0, 1, -1}) if (isRail(world, px, py + dy, pz)) return new Track(world, px, py + dy, pz);
            return null;
        }

        int neighbours() {
            int n = 0;
            if (at(x, y, z - 1) != null) n++;
            if (at(x, y, z + 1) != null) n++;
            if (at(x - 1, y, z) != null) n++;
            if (at(x + 1, y, z) != null) n++;
            return n;
        }

        private boolean leadsTo(int px, int pz) {
            for (int[] e : ends) if (e[0] == px && e[2] == pz) return true;
            return false;
        }

        /** Ends whose track is gone or does not lead back are free again. */
        private void dropLoose() {
            for (int i = ends.size() - 1; i >= 0; i--) {
                int[] e = ends.get(i);
                Track other = at(e[0], e[1], e[2]);
                if (other != null && other.leadsTo(x, z)) ends.set(i, new int[] {other.x, other.y, other.z});
                else ends.remove(i);
            }
        }

        private boolean takes(Track other) {
            return leadsTo(other.x, other.z) || ends.size() != 2;
        }

        private boolean canJoin(int px, int py, int pz) {
            Track other = at(px, py, pz);
            if (other == null) return false;
            other.dropLoose();
            return other.takes(this);
        }

        private int curve(boolean n, boolean s, boolean w, boolean e, int shape) {
            if (straight) return shape;
            if (s && e && !n && !w) return 6;
            if (s && w && !n && !e) return 7;
            if (n && w && !s && !e) return 8;
            if (n && e && !s && !w) return 9;
            return shape;
        }

        private int slope(int shape) {
            if (shape == 0) {
                if (isRail(world, x, y + 1, z - 1)) shape = 4;
                if (isRail(world, x, y + 1, z + 1)) shape = 5;
            } else if (shape == 1) {
                if (isRail(world, x + 1, y + 1, z)) shape = 2;
                if (isRail(world, x - 1, y + 1, z)) shape = 3;
            }
            return Math.max(shape, 0);
        }

        private int metaOf(int shape) {
            return straight ? world.getBlockMeta(x, y, z) & 8 | shape : shape;
        }

        private void join(Track other) {
            ends.add(new int[] {other.x, other.y, other.z});
            boolean n = leadsTo(x, z - 1), s = leadsTo(x, z + 1), w = leadsTo(x - 1, z), e = leadsTo(x + 1, z);
            world.setBlockMeta(x, y, z, metaOf(slope(curve(n, s, w, e, w || e ? 1 : n || s ? 0 : -1))));
        }

        void place(boolean powered, boolean always) {
            boolean n = canJoin(x, y, z - 1), s = canJoin(x, y, z + 1), w = canJoin(x - 1, y, z), e = canJoin(x + 1, y, z);
            int shape = -1;
            if ((n || s) && !w && !e) shape = 0;
            if ((w || e) && !n && !s) shape = 1;
            shape = curve(n, s, w, e, shape);
            if (shape == -1) {
                if (n || s) shape = 0;
                if (w || e) shape = 1;
                if (!straight && powered) {
                    if (s && e) shape = 6;
                    if (w && s) shape = 7;
                    if (e && n) shape = 9;
                    if (n && w) shape = 8;
                } else if (!straight) {
                    if (n && w) shape = 8;
                    if (e && n) shape = 9;
                    if (w && s) shape = 7;
                    if (s && e) shape = 6;
                }
            }
            shape = slope(shape);
            setEnds(shape);
            int meta = metaOf(shape);
            if (!always && world.getBlockMeta(x, y, z) == meta) return;
            world.setBlockMeta(x, y, z, meta);
            for (int[] end : List.copyOf(ends)) {
                Track other = at(end[0], end[1], end[2]);
                if (other == null) continue;
                other.dropLoose();
                if (other.takes(this)) other.join(this);
            }
        }
    }
}
