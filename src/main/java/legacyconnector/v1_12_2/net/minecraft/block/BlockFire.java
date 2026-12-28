package legacyconnector.v1_12_2.net.minecraft.block;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.material.MapColor;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyBool;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyInteger;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockFaceShape;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.util.BlockRenderLayer;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/**
 * 1.12.2 fire. The game's own fire burns as the modern block, a mod's fire by the rules below; the odds mods give a block through {@link #setFireInfo}
 * of the game's fire reach the modern fire too, so their blocks burn in game. Its state keeps the age (metadata) and the faces it burns on.
 */
public class BlockFire extends Block {
    public static final PropertyInteger AGE = PropertyInteger.create("age", 0, 15);
    public static final PropertyBool NORTH = PropertyBool.create("north");
    public static final PropertyBool EAST = PropertyBool.create("east");
    public static final PropertyBool SOUTH = PropertyBool.create("south");
    public static final PropertyBool WEST = PropertyBool.create("west");
    public static final PropertyBool UPPER = PropertyBool.create("up");
    /** Each fire has its own tables, and the blocks ask those of the game's fire. */
    private final java.util.Map<Block, Integer> encouragements = java.util.Collections.synchronizedMap(new java.util.IdentityHashMap<>());
    private final java.util.Map<Block, Integer> flammabilities = java.util.Collections.synchronizedMap(new java.util.IdentityHashMap<>());
    private boolean mcc$filled;
    /** Whether a block got odds before it was registered. */
    private static volatile boolean mcc$early;

    protected BlockFire() {
        super(Material.FIRE);
        setDefaultState(blockState.getBaseState().withProperty(AGE, 0).withProperty(NORTH, false).withProperty(EAST, false)
                .withProperty(SOUTH, false).withProperty(WEST, false).withProperty(UPPER, false));
        setTickRandomly(true);
    }

    /** The game's own fire table. The modern fire already has it. */
    public static void init() {
        mcc$game().mcc$fill();
    }

    private static BlockFire mcc$game() {
        return legacyconnector.v1_12_2.net.minecraft.init.Blocks.FIRE;
    }

    /** The table of the game's fire, read for the first time: its own blocks, except where a mod gave odds already. A mod's own fire starts with an empty one, as it did. */
    private void mcc$fill() {
        if (mcc$filled || this != mcc$game()) return;
        synchronized (encouragements) {
            if (mcc$filled) return;
            mcc$fillVanilla();
            mcc$filled = true;
        }
    }

    private void mcc$fillVanilla() {
        mcc$vanilla(5, 20, legacyconnector.v1_12_2.net.minecraft.init.Blocks.PLANKS, legacyconnector.v1_12_2.net.minecraft.init.Blocks.DOUBLE_WOODEN_SLAB, legacyconnector.v1_12_2.net.minecraft.init.Blocks.WOODEN_SLAB, legacyconnector.v1_12_2.net.minecraft.init.Blocks.OAK_FENCE_GATE, legacyconnector.v1_12_2.net.minecraft.init.Blocks.SPRUCE_FENCE_GATE,
                legacyconnector.v1_12_2.net.minecraft.init.Blocks.BIRCH_FENCE_GATE, legacyconnector.v1_12_2.net.minecraft.init.Blocks.JUNGLE_FENCE_GATE, legacyconnector.v1_12_2.net.minecraft.init.Blocks.DARK_OAK_FENCE_GATE, legacyconnector.v1_12_2.net.minecraft.init.Blocks.ACACIA_FENCE_GATE, legacyconnector.v1_12_2.net.minecraft.init.Blocks.OAK_FENCE,
                legacyconnector.v1_12_2.net.minecraft.init.Blocks.SPRUCE_FENCE, legacyconnector.v1_12_2.net.minecraft.init.Blocks.BIRCH_FENCE, legacyconnector.v1_12_2.net.minecraft.init.Blocks.JUNGLE_FENCE, legacyconnector.v1_12_2.net.minecraft.init.Blocks.DARK_OAK_FENCE, legacyconnector.v1_12_2.net.minecraft.init.Blocks.ACACIA_FENCE, legacyconnector.v1_12_2.net.minecraft.init.Blocks.OAK_STAIRS,
                legacyconnector.v1_12_2.net.minecraft.init.Blocks.BIRCH_STAIRS, legacyconnector.v1_12_2.net.minecraft.init.Blocks.SPRUCE_STAIRS, legacyconnector.v1_12_2.net.minecraft.init.Blocks.JUNGLE_STAIRS, legacyconnector.v1_12_2.net.minecraft.init.Blocks.ACACIA_STAIRS, legacyconnector.v1_12_2.net.minecraft.init.Blocks.DARK_OAK_STAIRS);
        mcc$vanilla(5, 5, legacyconnector.v1_12_2.net.minecraft.init.Blocks.LOG, legacyconnector.v1_12_2.net.minecraft.init.Blocks.LOG2);
        mcc$vanilla(30, 60, legacyconnector.v1_12_2.net.minecraft.init.Blocks.LEAVES, legacyconnector.v1_12_2.net.minecraft.init.Blocks.LEAVES2);
        mcc$vanilla(30, 20, legacyconnector.v1_12_2.net.minecraft.init.Blocks.BOOKSHELF);
        mcc$vanilla(15, 100, legacyconnector.v1_12_2.net.minecraft.init.Blocks.TNT);
        mcc$vanilla(60, 100, legacyconnector.v1_12_2.net.minecraft.init.Blocks.TALLGRASS, legacyconnector.v1_12_2.net.minecraft.init.Blocks.DOUBLE_PLANT, legacyconnector.v1_12_2.net.minecraft.init.Blocks.YELLOW_FLOWER, legacyconnector.v1_12_2.net.minecraft.init.Blocks.RED_FLOWER, legacyconnector.v1_12_2.net.minecraft.init.Blocks.DEADBUSH);
        mcc$vanilla(30, 60, legacyconnector.v1_12_2.net.minecraft.init.Blocks.WOOL);
        mcc$vanilla(15, 100, legacyconnector.v1_12_2.net.minecraft.init.Blocks.VINE);
        mcc$vanilla(5, 5, legacyconnector.v1_12_2.net.minecraft.init.Blocks.COAL_BLOCK);
        mcc$vanilla(60, 20, legacyconnector.v1_12_2.net.minecraft.init.Blocks.HAY_BLOCK, legacyconnector.v1_12_2.net.minecraft.init.Blocks.CARPET);
    }

    private void mcc$vanilla(int encouragement, int flammability, Block... blocks) {
        for (Block block : blocks) {
            encouragements.putIfAbsent(block, encouragement);
            flammabilities.putIfAbsent(block, flammability);
        }
    }

    private int mcc$odds(java.util.Map<Block, Integer> table, Block block) {
        mcc$fill();
        return table.getOrDefault(block, 0);
    }

    /** How eagerly fire spreads to the block and how fast it burns away; the modern fire learns what the game's fire is told, for each kind of the block. */
    public void setFireInfo(Block blockIn, int encouragement, int flammability) {
        if (blockIn == legacyconnector.v1_12_2.net.minecraft.init.Blocks.AIR) throw new IllegalArgumentException("Tried to set air on fire... This is bad.");
        encouragements.put(blockIn, encouragement);
        flammabilities.put(blockIn, flammability);
        if (this != mcc$game()) return;
        if (blockIn.mcc$modern == null) mcc$early = true;
        mcc$tell(blockIn, encouragement, flammability);
    }

    /**
     * A block has its modern block now. Many mods give a block its odds in its constructor, before it is registered; the modern fire hears of them here.
     *
     * @param before the block it replaces under the same name, whose odds end with it, or null
     */
    public static void mcc$registered(Block block, Block before) {
        if (!mcc$early && before == null) return;
        BlockFire fire = mcc$game();
        if (fire == null) return;
        if (fire.flammabilities.containsKey(block) || before != null && fire.flammabilities.containsKey(before)) {
            mcc$tell(block, fire.encouragements.getOrDefault(block, 0), fire.flammabilities.getOrDefault(block, 0));
        }
    }

    private static void mcc$tell(Block blockIn, int encouragement, int flammability) {
        var fire = (net.minecraft.world.level.block.FireBlock) net.minecraft.world.level.block.Blocks.FIRE;
        java.util.Set<net.minecraft.world.level.block.Block> told = new java.util.HashSet<>();
        if (blockIn.mcc$modern instanceof net.minecraft.world.level.block.Block m) told.add(m);
        if (blockIn.mcc$vanilla != null) {
            for (IBlockState kind : blockIn.getBlockState().getValidStates()) {
                var state = org.kylebeep.legacyconnector.v1_12_2.bridge.StatesBridge1122.toModern(kind);
                if (state != null && !state.isAir()) told.add(state.getBlock());
            }
        }
        for (var m : told) fire.setFlammable(m, encouragement, flammability);
    }

    /** The chance (out of 300) that fire next to this block spreads (1.12.2 {@code getEncouragement}, as {@link #setFireInfo} recorded it). */
    public int getEncouragement(Block blockIn) {
        return mcc$encouragement(blockIn);
    }

    /** The fire spread chance recorded for a block (0 when none). */
    public int mcc$encouragement(Block block) {
        return mcc$odds(encouragements, block);
    }

    /** The burn chance recorded for a block (0 when none). */
    public int mcc$flammability(Block block) {
        return mcc$odds(flammabilities, block);
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess worldIn, BlockPos pos) {
        if (!worldIn.getBlockState(pos.down()).isSideSolid(worldIn, pos.down(), EnumFacing.UP) && !canCatchFire(worldIn, pos.down(), EnumFacing.UP)) {
            return state.withProperty(NORTH, canCatchFire(worldIn, pos.north(), EnumFacing.SOUTH))
                    .withProperty(EAST, canCatchFire(worldIn, pos.east(), EnumFacing.WEST))
                    .withProperty(SOUTH, canCatchFire(worldIn, pos.south(), EnumFacing.NORTH))
                    .withProperty(WEST, canCatchFire(worldIn, pos.west(), EnumFacing.EAST))
                    .withProperty(UPPER, canCatchFire(worldIn, pos.up(), EnumFacing.DOWN));
        }
        return getDefaultState();
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState blockState, IBlockAccess worldIn, BlockPos pos) {
        return NULL_AABB;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public int quantityDropped(Random random) {
        return 0;
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return legacyconnector.v1_12_2.net.minecraft.init.Items.AIR;
    }

    protected boolean canDie(World worldIn, BlockPos pos) {
        return worldIn.isRainingAt(pos) || worldIn.isRainingAt(pos.west()) || worldIn.isRainingAt(pos.east())
                || worldIn.isRainingAt(pos.north()) || worldIn.isRainingAt(pos.south());
    }

    @Override
    public int tickRate(World worldIn) {
        return 30;
    }

    @Override
    public boolean isCollidable() {
        return false;
    }

    /** Forge: whether the block at a position burns from that side. */
    public boolean canCatchFire(IBlockAccess world, BlockPos pos, EnumFacing face) {
        boolean value = world.getBlockState(pos).getBlock().isFlammable(world, pos, face);
        return org.kylebeep.legacyconnector.v1_12_2.bridge.CoremodSites1122.canCatchFire(value, world, pos);
    }

    /** Fire stays on a solid top face or next to something that burns. */
    @Override
    public boolean canPlaceBlockAt(World worldIn, BlockPos pos) {
        return worldIn.getBlockState(pos.down()).isTopSolid() || canNeighborCatchFire(worldIn, pos);
    }

    private boolean canNeighborCatchFire(World worldIn, BlockPos pos) {
        for (EnumFacing f : EnumFacing.values()) if (canCatchFire(worldIn, pos.offset(f), f.getOpposite())) return true;
        return false;
    }

    @Override
    public void onBlockAdded(World worldIn, BlockPos pos, IBlockState state) {
        if (!canPlaceBlockAt(worldIn, pos)) worldIn.setBlockToAir(pos);
        else worldIn.scheduleUpdate(pos, this, tickRate(worldIn) + worldIn.rand.nextInt(10));
    }

    @Override
    public MapColor getMapColor(IBlockState state, IBlockAccess worldIn, BlockPos pos) {
        return MapColor.TNT;
    }

    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(AGE, meta);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(AGE);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, AGE, NORTH, EAST, SOUTH, WEST, UPPER);
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess worldIn, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    /** The burn chance recorded for a block ({@link #setFireInfo}), 0 when none. */
    public int getFlammability(Block blockIn) {
        return mcc$flammability(blockIn);
    }

    /** Whether the block at a position can burn (any face). */
    public boolean canCatchFire(IBlockAccess world, BlockPos pos) {
        return canCatchFire(world, pos, EnumFacing.UP);
    }

    /** The crackle, and smoke from what burns: over a floor from the whole block, else at each side fire has caught. */
    @Override
    public void randomDisplayTick(legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState stateIn, legacyconnector.v1_12_2.net.minecraft.world.World worldIn,
            legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos, java.util.Random rand) {
        if (org.kylebeep.legacyconnector.v1_12_2.bridge.VanillaSwap1122.superToVanilla(this)) return; // a swapped vanilla block's super call
        if (rand.nextInt(24) == 0) {
            worldIn.playSound(pos.getX() + 0.5F, pos.getY() + 0.5F, pos.getZ() + 0.5F, legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.BLOCK_FIRE_AMBIENT,
                    legacyconnector.v1_12_2.net.minecraft.util.SoundCategory.BLOCKS, 1.0F + rand.nextFloat(), rand.nextFloat() * 0.7F + 0.3F, false);
        }
        var smoke = legacyconnector.v1_12_2.net.minecraft.util.EnumParticleTypes.SMOKE_LARGE;
        BlockFire fire = legacyconnector.v1_12_2.net.minecraft.init.Blocks.FIRE;
        if (worldIn.getBlockState(pos.down()).isSideSolid(worldIn, pos.down(), EnumFacing.UP) || fire.canCatchFire(worldIn, pos.down(), EnumFacing.UP)) {
            for (int i = 0; i < 3; ++i) {
                worldIn.spawnParticle(smoke, pos.getX() + rand.nextDouble(), pos.getY() + rand.nextDouble() * 0.5D + 0.5D, pos.getZ() + rand.nextDouble(), 0.0D, 0.0D, 0.0D);
            }
            return;
        }
        double thin = 0.10000000149011612D;
        if (fire.canCatchFire(worldIn, pos.west(), EnumFacing.EAST)) {
            for (int i = 0; i < 2; ++i) {
                worldIn.spawnParticle(smoke, pos.getX() + rand.nextDouble() * thin, pos.getY() + rand.nextDouble(), pos.getZ() + rand.nextDouble(), 0.0D, 0.0D, 0.0D);
            }
        }
        if (fire.canCatchFire(worldIn, pos.east(), EnumFacing.WEST)) {
            for (int i = 0; i < 2; ++i) {
                worldIn.spawnParticle(smoke, pos.getX() + 1 - rand.nextDouble() * thin, pos.getY() + rand.nextDouble(), pos.getZ() + rand.nextDouble(), 0.0D, 0.0D, 0.0D);
            }
        }
        if (fire.canCatchFire(worldIn, pos.north(), EnumFacing.SOUTH)) {
            for (int i = 0; i < 2; ++i) {
                worldIn.spawnParticle(smoke, pos.getX() + rand.nextDouble(), pos.getY() + rand.nextDouble(), pos.getZ() + rand.nextDouble() * thin, 0.0D, 0.0D, 0.0D);
            }
        }
        if (fire.canCatchFire(worldIn, pos.south(), EnumFacing.NORTH)) {
            for (int i = 0; i < 2; ++i) {
                worldIn.spawnParticle(smoke, pos.getX() + rand.nextDouble(), pos.getY() + rand.nextDouble(), pos.getZ() + 1 - rand.nextDouble() * thin, 0.0D, 0.0D, 0.0D);
            }
        }
        if (fire.canCatchFire(worldIn, pos.up(), EnumFacing.DOWN)) {
            for (int i = 0; i < 2; ++i) {
                worldIn.spawnParticle(smoke, pos.getX() + rand.nextDouble(), pos.getY() + 1 - rand.nextDouble() * thin, pos.getZ() + rand.nextDouble(), 0.0D, 0.0D, 0.0D);
            }
        }
    }

    // ------------------------------------------------------------------ a mod's fire

    @Override
    public boolean requiresUpdates() {
        return false;
    }

    @Override
    public void neighborChanged(legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState state, legacyconnector.v1_12_2.net.minecraft.world.World world, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos, Block block, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos from) {
        if (mcc$tellGame(world, pos, block, from)) return;
        if (org.kylebeep.legacyconnector.v1_12_2.bridge.VanillaSwap1122.superToVanilla(this) || mcc$vanilla != null) return;
        if (!world.getBlockState(pos.down()).isTopSolid() && !canNeighborCatchFire(world, pos)) world.setBlockToAir(pos);
    }

    /** It ages, goes out in rain, without fuel or by chance, eats what burns beside it and jumps up to four blocks high. */
    @Override
    public void updateTick(legacyconnector.v1_12_2.net.minecraft.world.World world, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos, legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState state, java.util.Random random) {
        if (org.kylebeep.legacyconnector.v1_12_2.bridge.VanillaSwap1122.superToVanilla(this) || mcc$vanilla != null) return;
        if (!world.getGameRules().getBoolean("doFireTick") || !world.isAreaLoaded(pos, 2)) return;
        if (!canPlaceBlockAt(world, pos)) world.setBlockToAir(pos);
        boolean eternal = world.getBlockState(pos.down()).getBlock().isFireSource(world, pos.down(), legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.UP);
        int age = state.getValue(AGE);
        if (!eternal && world.isRaining() && canDie(world, pos) && random.nextFloat() < 0.2F + age * 0.03F) {
            world.setBlockToAir(pos);
            return;
        }
        if (age < 15) {
            state = state.withProperty(AGE, age + random.nextInt(3) / 2);
            world.setBlockState(pos, state, 4);
        }
        world.scheduleUpdate(pos, this, tickRate(world) + random.nextInt(10));
        if (!eternal && !canNeighborCatchFire(world, pos)) {
            if (!world.getBlockState(pos.down()).isSideSolid(world, pos.down(), legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.UP) || age > 3) world.setBlockToAir(pos);
            return;
        }
        if (!eternal && !canCatchFire(world, pos.down(), legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.UP) && age == 15 && random.nextInt(4) == 0) {
            world.setBlockToAir(pos);
            return;
        }
        boolean humid = world.isBlockinHighHumidity(pos);
        int less = humid ? -50 : 0;
        mcc$tryCatchFire(world, pos.east(), 300 + less, random, age, legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.WEST);
        mcc$tryCatchFire(world, pos.west(), 300 + less, random, age, legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.EAST);
        mcc$tryCatchFire(world, pos.down(), 250 + less, random, age, legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.UP);
        mcc$tryCatchFire(world, pos.up(), 250 + less, random, age, legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.DOWN);
        mcc$tryCatchFire(world, pos.north(), 300 + less, random, age, legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.SOUTH);
        mcc$tryCatchFire(world, pos.south(), 300 + less, random, age, legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.NORTH);
        for (int x = -1; x <= 1; ++x) {
            for (int z = -1; z <= 1; ++z) {
                for (int y = -1; y <= 4; ++y) {
                    if (x == 0 && y == 0 && z == 0) continue;
                    legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos to = pos.add(x, y, z);
                    int fuel = mcc$fuelAround(world, to);
                    if (fuel <= 0) continue;
                    int chance = (fuel + 40 + world.getDifficulty().getId() * 7) / (age + 30);
                    if (humid) chance /= 2;
                    if (chance > 0 && random.nextInt(y > 1 ? 100 + (y - 1) * 100 : 100) <= chance && !(world.isRaining() && canDie(world, to))) {
                        world.setBlockState(to, state.withProperty(AGE, Math.min(15, age + random.nextInt(5) / 4)), 3);
                    }
                }
            }
        }
    }

    /** Vanilla's private {@code tryCatchFire}: the block there burns away or turns into this fire; TNT is lit. */
    private void mcc$tryCatchFire(legacyconnector.v1_12_2.net.minecraft.world.World world, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos, int sides, java.util.Random random, int age, legacyconnector.v1_12_2.net.minecraft.util.EnumFacing face) {
        legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState burnt = world.getBlockState(pos);
        if (random.nextInt(sides) >= burnt.getBlock().getFlammability(world, pos, face)) return;
        if (random.nextInt(age + 10) < 5 && !world.isRainingAt(pos)) {
            world.setBlockState(pos, getDefaultState().withProperty(AGE, Math.min(15, age + random.nextInt(5) / 4)), 3);
        } else {
            world.setBlockToAir(pos);
        }
        if (burnt.getBlock() == legacyconnector.v1_12_2.net.minecraft.init.Blocks.TNT) legacyconnector.v1_12_2.net.minecraft.init.Blocks.TNT.onPlayerDestroy(world, pos, burnt.withProperty(BlockTNT.EXPLODE, true));
    }

    /** Vanilla's private {@code getNeighborEncouragement}: how much the blocks around an empty place feed a fire there. */
    private int mcc$fuelAround(legacyconnector.v1_12_2.net.minecraft.world.World world, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos) {
        if (!world.isAirBlock(pos)) return 0;
        int most = 0;
        for (legacyconnector.v1_12_2.net.minecraft.util.EnumFacing side : legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.values()) {
            most = Math.max(world.getBlockState(pos.offset(side)).getBlock().getFireSpreadSpeed(world, pos.offset(side), side.getOpposite()), most);
        }
        return most;
    }
}
