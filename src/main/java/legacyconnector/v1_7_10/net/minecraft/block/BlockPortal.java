package legacyconnector.v1_7_10.net.minecraft.block;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.item.ItemMonsterPlacer;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/**
 * Generated shell of the 1.7.10 class {@code net.minecraft.block.BlockPortal}: correct type hierarchy for {@code instanceof} checks and
 * subclassing, legacy constructors, inherited default behaviour. Vanilla-specific logic is not ported yet.
 * Regenerate with tools/gen_vanilla_shims.py; replace with a hand-written class to add behaviour.
 */
public class BlockPortal extends legacyconnector.v1_7_10.net.minecraft.block.BlockBreakable {
    public BlockPortal(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    protected BlockPortal(legacyconnector.v1_7_10.net.minecraft.block.material.Material material) {
        super(material);
        setTickRandomly(true);
    }

    public BlockPortal() {
        this(legacyconnector.v1_7_10.net.minecraft.block.material.Material.portal);
        // 1.7.10's constructor named the vanilla texture: a mod portal that sets none looks like the nether portal
        this.textureName = "portal";
        setTickRandomly(true);
    }

    /** Frame-size table by axis (1 = along x, 2 = along z): {width direction, other direction}; read by mods' portal-size helpers. */
    public static final int[][] field_150001_a = {new int[0], {3, 1}, {2, 0}};

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public int quantityDropped(java.util.Random random) {
        return 0;
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB getCollisionBoundingBoxFromPool(
            legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z) {
        return null;
    }

    /** The thin slab of 1.7.10's portal along its axis (metadata 1 = along x, 2 = along z, 0 = guess from neighbours). */
    @Override
    public void setBlockBoundsBasedOnState(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        int axis = func_149999_b(world.getBlockMetadata(x, y, z));
        if (axis == 0) axis = world.getBlock(x - 1, y, z) != this && world.getBlock(x + 1, y, z) != this ? 2 : 1;
        float hx = axis == 1 ? 0.5F : 0.125F;
        float hz = axis == 1 ? 0.125F : 0.5F;
        setBlockBounds(0.5F - hx, 0.0F, 0.5F - hz, 0.5F + hx, 1.0F, 0.5F + hz);
    }

    /** The orientation bits of a portal block's metadata (1 = along x, 2 = along z). */
    public static int func_149999_b(int meta) {
        return meta & 3;
    }

    /** Fills an obsidian frame around the position with portal blocks (either axis); false when there is no valid frame. */
    public boolean tryToCreatePortal(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z) {
        if (world == null) return false;
        net.minecraft.world.level.Level level = world.mcc$liveLevel();
        if (level == null) {
            // a chunk being generated: the frame is looked for in the blocks of the region
            for (int axis = 1; axis <= 2; axis++) {
                Size size = new Size(world, x, y, z, axis);
                if (size.func_150860_b() && size.portals == 0) {
                    size.func_150859_c();
                    return true;
                }
            }
            return false;
        }
        net.minecraft.core.BlockPos pos = new net.minecraft.core.BlockPos(x, y, z);
        for (net.minecraft.core.Direction.Axis axis : new net.minecraft.core.Direction.Axis[] {
                net.minecraft.core.Direction.Axis.X, net.minecraft.core.Direction.Axis.Z}) {
            var shape = net.minecraft.world.level.portal.PortalShape.findEmptyPortalShape(level, pos, axis);
            if (shape.isPresent()) {
                shape.get().createPortalBlocks();
                return true;
            }
        }
        return false;
    }

    /** The opening of an obsidian frame around a position along one axis (1 = x, 2 = z), measured block by block as 1.7.10 did. */
    public static class Size {
        private final legacyconnector.v1_7_10.net.minecraft.world.World world;
        private final int axis;
        /** The directions towards the corner the opening is measured from, and away from it. */
        private final int back, along;
        private int portals;
        private int cornerX, cornerY, cornerZ;
        private boolean found;
        private int height, width;

        public Size(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, int axis) {
            this.world = world;
            this.axis = axis;
            this.back = field_150001_a[axis][0];
            this.along = field_150001_a[axis][1];
            int from = y, bottom = world.mcc$buildBottom();
            while (y > from - 21 && y > bottom && func_150857_a(world.getBlock(x, y - 1, z))) y--;
            int left = func_150853_a(x, y, z, back) - 1;
            if (left >= 0) {
                cornerX = x + left * legacyconnector.v1_7_10.net.minecraft.util.Direction.offsetX[back];
                cornerY = y;
                cornerZ = z + left * legacyconnector.v1_7_10.net.minecraft.util.Direction.offsetZ[back];
                width = func_150853_a(cornerX, cornerY, cornerZ, along);
                found = width >= 2 && width <= 21;
                if (!found) width = 0;
            }
            if (found) height = func_150858_a();
        }

        /** Steps over a floor of obsidian until the obsidian of the side; 0 when it does not come within 22. */
        protected int func_150853_a(int x, int y, int z, int direction) {
            int dx = legacyconnector.v1_7_10.net.minecraft.util.Direction.offsetX[direction], dz = legacyconnector.v1_7_10.net.minecraft.util.Direction.offsetZ[direction];
            int i = 0;
            while (i < 22 && func_150857_a(world.getBlock(x + dx * i, y, z + dz * i)) && obsidian(x + dx * i, y - 1, z + dz * i)) i++;
            return obsidian(x + dx * i, y, z + dz * i) ? i : 0;
        }

        protected int func_150858_a() {
            int dx = legacyconnector.v1_7_10.net.minecraft.util.Direction.offsetX[along], dz = legacyconnector.v1_7_10.net.minecraft.util.Direction.offsetZ[along];
            height = 0;
            rows:
            for (; height < 21; height++) {
                int y = cornerY + height;
                for (int i = 0; i < width; i++) {
                    int x = cornerX + i * dx, z = cornerZ + i * dz;
                    Block block = world.getBlock(x, y, z);
                    if (!func_150857_a(block)) break rows;
                    if (block == legacyconnector.v1_7_10.net.minecraft.init.Blocks.portal) portals++;
                    if (i == 0 && !obsidian(x - dx, y, z - dz) || i == width - 1 && !obsidian(x + dx, y, z + dz)) break rows;
                }
            }
            for (int i = 0; i < width; i++) {
                if (!obsidian(cornerX + i * dx, cornerY + height, cornerZ + i * dz)) {
                    height = 0;
                    break;
                }
            }
            if (height >= 3 && height <= 21) return height;
            found = false;
            width = 0;
            height = 0;
            return 0;
        }

        /** What an opening may hold: air, fire and portal. */
        protected boolean func_150857_a(Block block) {
            return block.getMaterial() == legacyconnector.v1_7_10.net.minecraft.block.material.Material.air || block == legacyconnector.v1_7_10.net.minecraft.init.Blocks.fire
                    || block == legacyconnector.v1_7_10.net.minecraft.init.Blocks.portal;
        }

        private boolean obsidian(int x, int y, int z) {
            return world.getBlock(x, y, z) == legacyconnector.v1_7_10.net.minecraft.init.Blocks.obsidian;
        }

        /** Whether there is a frame of a portal's size. */
        public boolean func_150860_b() {
            return found && width >= 2 && width <= 21 && height >= 3 && height <= 21;
        }

        /** Fills it. */
        public void func_150859_c() {
            for (int i = 0; i < width; i++) {
                int x = cornerX + legacyconnector.v1_7_10.net.minecraft.util.Direction.offsetX[along] * i, z = cornerZ + legacyconnector.v1_7_10.net.minecraft.util.Direction.offsetZ[along] * i;
                for (int up = 0; up < height; up++) world.setBlock(x, cornerY + up, z, legacyconnector.v1_7_10.net.minecraft.init.Blocks.portal, axis, 2);
            }
        }
    }

    /** MCP name of {@link #tryToCreatePortal}. */
    public boolean func_150000_e(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z) {
        return tryToCreatePortal(world, x, y, z);
    }

    @Override
    public void onEntityCollidedWithBlock(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z,
            legacyconnector.v1_7_10.net.minecraft.entity.Entity entity) {
        if (legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$ridingEntity(entity) == null
                && legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$riddenByEntity(entity) == null) entity.setInPortal();
    }

    /** The portal hum now and then, and four particles drawn in from both sides of the sheet. */
    @Override
    public void randomDisplayTick(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, java.util.Random random) {
        if (mcc$vanilla != null) {
            super.randomDisplayTick(world, x, y, z, random); // the game's own block shows its own
            return;
        }
        if (random.nextInt(100) == 0) {
            world.playSound(x + 0.5D, y + 0.5D, z + 0.5D, "portal.portal", 0.5F, random.nextFloat() * 0.4F + 0.8F, false);
        }
        for (int i = 0; i < 4; ++i) {
            double px = x + random.nextFloat();
            double py = y + random.nextFloat();
            double pz = z + random.nextFloat();
            int side = random.nextInt(2) * 2 - 1;
            double vx = (random.nextFloat() - 0.5D) * 0.5D;
            double vy = (random.nextFloat() - 0.5D) * 0.5D;
            double vz = (random.nextFloat() - 0.5D) * 0.5D;
            if (world.getBlock(x - 1, y, z) != this && world.getBlock(x + 1, y, z) != this) {
                px = x + 0.5D + 0.25D * side;
                vx = random.nextFloat() * 2.0F * side;
            } else {
                pz = z + 0.5D + 0.25D * side;
                vz = random.nextFloat() * 2.0F * side;
            }
            world.spawnParticle("portal", px, py, pz, vx, vy, vz);
        }
    }

    // ------------------------------------------------------------------ what a mod's portal inherits; the game's is asked in its modern block

    /** Now and then, in a world with a sky and the more the harder the game, a zombie pigman steps out at the foot of the portal. */
    @Override
    public void updateTick(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, java.util.Random random) {
        super.updateTick(world, x, y, z, random);
        if (mcc$vanilla != null || !legacyconnector.v1_7_10.net.minecraft.world.World.mcc$get$provider(world).isSurfaceWorld() || !world.getGameRules().getGameRuleBooleanValue("doMobSpawning")
                || random.nextInt(2000) >= legacyconnector.v1_7_10.net.minecraft.world.World.mcc$get$difficultySetting(world).getDifficultyId()) return;
        int foot = y;
        while (!legacyconnector.v1_7_10.net.minecraft.world.World.doesBlockHaveSolidTopSurface(world, x, foot, z) && foot > world.mcc$buildBottom()) --foot;
        if (foot <= world.mcc$buildBottom() || world.getBlock(x, foot + 1, z).isNormalCube()) return;
        var pigman = legacyconnector.v1_7_10.net.minecraft.item.ItemMonsterPlacer.spawnCreature(world, 57, x + 0.5D, foot + 1.1D, z + 0.5D);
        if (pigman != null) legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$set$timeUntilPortal(pigman, pigman.getPortalCooldown());
    }

    /** Only the two broad faces of the sheet, not the seams between its blocks. */
    @Override
    public boolean shouldSideBeRendered(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z, int side) {
        if (mcc$vanilla != null) return super.shouldSideBeRendered(world, x, y, z, side);
        int axis = 0;
        if (world.getBlock(x, y, z) == this) {
            axis = func_149999_b(world.getBlockMetadata(x, y, z));
            if (axis == 0 || axis == 2 && side != 5 && side != 4 || axis == 1 && side != 3 && side != 2) return false;
        }
        boolean west = world.getBlock(x - 1, y, z) == this && world.getBlock(x - 2, y, z) != this;
        boolean east = world.getBlock(x + 1, y, z) == this && world.getBlock(x + 2, y, z) != this;
        boolean north = world.getBlock(x, y, z - 1) == this && world.getBlock(x, y, z - 2) != this;
        boolean south = world.getBlock(x, y, z + 1) == this && world.getBlock(x, y, z + 2) != this;
        boolean alongX = west || east || axis == 1;
        boolean alongZ = north || south || axis == 2;
        return alongX && (side == 4 || side == 5) || alongZ && (side == 2 || side == 3);
    }

    /** Nothing is picked. */
    @Override
    public legacyconnector.v1_7_10.net.minecraft.item.Item getItem(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z) {
        return mcc$vanilla != null ? super.getItem(world, x, y, z) : null;
    }

    /**
     * 1.7.10 looked for a whole frame filled with fire and the nether portal's own block, which a mod's portal is not: one that leaves this method to the
     * game goes out at the next change beside it, unless its metadata names no direction the game knows. (Up to 1.6.4 the game counted the block itself.)
     */
    @Override
    public void onNeighborBlockChange(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, Block block) {
        if (mcc$vanilla != null || legacyconnector.v1_6_4.net.minecraft.util.Ids.idEraClass(getClass())) super.onNeighborBlockChange(world, x, y, z, block);
        else if (func_149999_b(world.getBlockMetadata(x, y, z)) != 3) world.setBlock(x, y, z, legacyconnector.v1_7_10.net.minecraft.init.Blocks.air);
    }
}
