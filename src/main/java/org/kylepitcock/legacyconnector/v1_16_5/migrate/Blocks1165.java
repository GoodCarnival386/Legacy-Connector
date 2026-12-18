package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.entity.player.Player;

/**
 * Forge 36's {@code IForgeBlockState} and {@code IForgeBlock} methods that 1.17 to 1.21.1 renamed, reshaped or dropped, called on a block state or a
 * block (forward stage A1). Calls only: a 1.16 override that NeoForge should reach gets a bridge row (forward/1.16.5/mc-bridges.tsv).
 */
public final class Blocks1165 {
    private Blocks1165() {}

    // ---- block state calls --------------------------------------------------------------------------------------------------------------------

    /**
     * {@code state.getExpDrop(level, pos, fortune, silkTouch)}: NeoForge asks with the breaker's tool instead of its enchantment levels. Silk touch
     * drops no experience, as Forge 36's blocks answered; fortune does not change any vanilla block's experience.
     */
    public static int expDrop(BlockState state, LevelReader level, BlockPos pos, int fortune, int silkTouch) {
        if (silkTouch > 0 || !(level instanceof LevelAccessor accessor)) return 0;
        return state.getExpDrop(accessor, pos, level.getBlockEntity(pos), null, ItemStack.EMPTY);
    }

    /** {@code state.getPickBlock(hit, world, pos, player)}: {@code getCloneItemStack}, which takes a level reader. */
    public static ItemStack pickBlock(BlockState state, HitResult hit, BlockGetter level, BlockPos pos, Player player) {
        if (level instanceof LevelReader reader) return state.getCloneItemStack(hit, reader, pos, player);
        return new ItemStack(state.getBlock());
    }

    /** {@code state.createTileEntity(world)}: the block's own block entity, at the origin until the level places it (as Forge 36 built it). */
    public static BlockEntity createTileEntity(BlockState state, BlockGetter level) {
        return state.getBlock() instanceof EntityBlock entity ? entity.newBlockEntity(BlockPos.ZERO, state) : null;
    }

    /** {@code state.hasTileEntity()} on a block: Forge 36's question, 1.17's {@code EntityBlock}. */
    public static boolean isEntityBlock(Block block) {
        return block instanceof EntityBlock;
    }

    /** {@code state.canBeReplacedByLeaves(world, pos)}: what a tree may grow its leaves into (1.20's {@code replaceable_by_trees} tag, air). */
    public static boolean canBeReplacedByLeaves(BlockState state, LevelReader level, BlockPos pos) {
        return state.isAir() || state.is(BlockTags.REPLACEABLE_BY_TREES);
    }

    /** {@code state.canBeReplacedByLogs(world, pos)}: Forge 36's answer, leaves and the ground a trunk grows through as well. */
    public static boolean canBeReplacedByLogs(BlockState state, LevelReader level, BlockPos pos) {
        return canBeReplacedByLeaves(state, level, pos) || state.is(BlockTags.LEAVES) || state.is(BlockTags.DIRT);
    }

    /** Block forms of the two (a call on a block, or {@code super.canBeReplacedByLeaves(...)}). */
    public static boolean canBeReplacedByLeaves(Block block, BlockState state, LevelReader level, BlockPos pos) {
        return canBeReplacedByLeaves(state, level, pos);
    }

    public static boolean canBeReplacedByLogs(Block block, BlockState state, LevelReader level, BlockPos pos) {
        return canBeReplacedByLogs(state, level, pos);
    }

    /** {@code state.canConnectRedstone(world, pos, side)}: NeoForge keeps it on the block only. */
    public static boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return state.getBlock().canConnectRedstone(state, level, pos, side);
    }

    /** {@code state.getAiPathNodeType(world, pos)}: the path type without a mob. */
    public static PathType pathType(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getBlockPathType(level, pos, null);
    }

    /** {@code state.canCreatureSpawn(world, pos, placement, type)}: the spawn placement's own test, as {@code isValidSpawn} answers it. */
    public static boolean canCreatureSpawn(BlockState state, LevelReader level, BlockPos pos, SpawnPlacementType placement, EntityType<?> type) {
        return placement.isSpawnPositionOk(level, pos, type);
    }

    /** {@code block.canCreatureSpawn(state, world, pos, placement, type)}, also as a super call: the state's vanilla spawn test. */
    public static boolean canCreatureSpawn(Block block, BlockState state, BlockGetter level, BlockPos pos, SpawnPlacementType placement, EntityType<?> type) {
        return level instanceof LevelReader reader ? placement.isSpawnPositionOk(reader, pos, type) : state.isValidSpawn(level, pos, type);
    }

    // ---- block calls --------------------------------------------------------------------------------------------------------------------------

    /** {@code block.getExpDrop(state, world, pos, fortune, silkTouch)} (a call or a super call): as {@link #expDrop(BlockState, LevelReader, BlockPos, int, int)}. */
    public static int expDrop(Block block, BlockState state, LevelReader level, BlockPos pos, int fortune, int silkTouch) {
        if (silkTouch > 0 || !(level instanceof LevelAccessor accessor)) return 0;
        return block.getExpDrop(state, accessor, pos, level.getBlockEntity(pos), null, ItemStack.EMPTY);
    }

    /** {@code super.getExpDrop(state, world, pos, fortune, silkTouch)}: Forge's default, no experience. */
    public static int expDropDefault(Block block, BlockState state, LevelReader level, BlockPos pos, int fortune, int silkTouch) {
        return 0;
    }

    /** {@code Block.shouldRenderFace(state, world, pos, face)}: 1.18 gave it the neighbour's position. */
    public static boolean shouldRenderFace(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        return Block.shouldRenderFace(state, level, pos, face, pos.relative(face));
    }

    /** {@code Block.isExceptionForConnection(block)}: 1.19 asks with a state. */
    public static boolean isExceptionForConnection(Block block) {
        return Block.isExceptionForConnection(block.defaultBlockState());
    }

    /** {@code block.onPlantGrow(state, world, pos, source)}: Forge 36 turned grass into dirt under a growing plant; 1.18 dropped the hook. */
    public static void onPlantGrow(Block block, BlockState state, LevelAccessor level, BlockPos pos, BlockPos source) {
        if (state.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK) || state.is(net.minecraft.world.level.block.Blocks.FARMLAND)
                || state.is(net.minecraft.world.level.block.Blocks.MYCELIUM) || state.is(net.minecraft.world.level.block.Blocks.PODZOL)) {
            level.setBlock(pos, net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState(), 2);
        }
    }

    /** {@code block.spawnAfterBreak(state, level, pos, tool)}: 1.19 added whether experience drops (yes, as before); the state reaches the block's own. */
    public static void spawnAfterBreak(Block block, BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, ItemStack tool) {
        state.spawnAfterBreak(level, pos, tool, true);
    }

    /** The experience flag {@code super.spawnAfterBreak(...)} gains (1.19): experience drops, as in 1.16. */
    public static boolean dropExperience() {
        return true;
    }

    /** {@code block.getOffsetType()}: 1.20 keeps only the offset function; a block with one is offset horizontally (vertical offsets are rare). */
    public static net.minecraft.world.level.block.state.BlockBehaviour.OffsetType offsetType(Block block) {
        return block.defaultBlockState().hasOffsetFunction() ? net.minecraft.world.level.block.state.BlockBehaviour.OffsetType.XZ
                : net.minecraft.world.level.block.state.BlockBehaviour.OffsetType.NONE;
    }

    /** {@code block.isPossibleToRespawnInThis()}: 1.20 asks with a state. */
    public static boolean isPossibleToRespawnInThis(Block block) {
        return block.isPossibleToRespawnInThis(block.defaultBlockState());
    }
}
