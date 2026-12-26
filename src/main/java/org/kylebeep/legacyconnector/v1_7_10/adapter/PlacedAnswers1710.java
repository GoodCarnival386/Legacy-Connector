package org.kylebeep.legacyconnector.v1_7_10.adapter;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.pathfinder.PathType;
import org.kylebeep.legacyconnector.core.degraded.LegacyCall;
import org.kylebeep.legacyconnector.v1_7_10.bridge.BlockAccessView;

/**
 * What a mod's block answers for the place it stands in, for the modern game's questions: {@code isReplaceable}, {@code isBeaconBase} and
 * {@code getBlocksMovement}. 1.7.10 asked the block; the modern game reads a property, a tag and the collision shape. Asked only of blocks that override the
 * method; null when the block failed, for the game's own answer.
 */
final class PlacedAnswers1710 {
    private PlacedAnswers1710() {}

    static Boolean replaceable(Block legacy, BlockGetter level, BlockPos pos) {
        try {
            return legacy.isReplaceable(BlockAccessView.of(level), pos.getX(), pos.getY(), pos.getZ());
        } catch (RuntimeException | LinkageError e) {
            LegacyCall.failed("isReplaceable", legacy, e, null);
            return null;
        }
    }

    static Boolean fertile(Block legacy, net.minecraft.world.level.Level level, BlockPos pos) {
        try {
            return legacy.isFertile(legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(level), pos.getX(), pos.getY(), pos.getZ());
        } catch (RuntimeException | LinkageError e) {
            LegacyCall.failed("isFertile", legacy, e, null);
            return null;
        }
    }

    static Boolean beaconBase(Block legacy, BlockGetter level, BlockPos pos, BlockPos beacon) {
        try {
            return legacy.isBeaconBase(BlockAccessView.of(level), pos.getX(), pos.getY(), pos.getZ(), beacon.getX(), beacon.getY(), beacon.getZ());
        } catch (RuntimeException | LinkageError e) {
            LegacyCall.failed("isBeaconBase", legacy, e, null);
            return null;
        }
    }

    /** 1.7.10's {@code getBlocksMovement} is true for a block mobs walk THROUGH. A liquid was judged by its material before the block was asked. */
    static PathType walkable(Block legacy, BlockGetter level, BlockPos pos) {
        if (legacy.getMaterial().isLiquid()) return null;
        try {
            return legacy.getBlocksMovement(BlockAccessView.of(level), pos.getX(), pos.getY(), pos.getZ()) ? PathType.OPEN : PathType.BLOCKED;
        } catch (RuntimeException | LinkageError e) {
            LegacyCall.failed("getBlocksMovement", legacy, e, null);
            return null;
        }
    }
}
