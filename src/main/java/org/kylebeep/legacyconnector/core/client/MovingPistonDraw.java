package org.kylebeep.legacyconnector.core.client;

import com.mojang.blaze3d.vertex.PoseStack;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityPiston;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonHeadBlock;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.PistonType;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122Block;
import org.kylebeep.legacyconnector.v1_12_2.bridge.StatesBridge1122;
import org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyBlockAdapter;

/** Draws a block a piston moves the way {@code TileEntityPistonRenderer} did, for the pistons and tile entities of old mods the game's renderer cannot draw. */
public final class MovingPistonDraw {
    private MovingPistonDraw() {}

    /** What is drawn: the block carried, the way it faces, how far it is, where that puts it and up to which progress a moving head has a short arm. */
    public record Move(BlockState moved, Direction facing, boolean extending, boolean source, float progress, float x, float y, float z, float shortUntil) {
        public static Move of(PistonMovingBlockEntity be, float partialTick) {
            return new Move(be.getMovedState(), be.getDirection(), be.isExtending(), be.isSourcePiston(), be.getProgress(partialTick), be.getXOff(partialTick), be.getYOff(partialTick),
                    be.getZOff(partialTick), 0.5F);
        }

        /** The one a 1.12.2 tile entity describes, or null for one that is no moving piston. */
        public static Move of(Object tile, float partialTick) {
            if (!(tile instanceof TileEntityPiston p) || p.getPistonState() == null || p.getFacing() == null) return null;
            return new Move(StatesBridge1122.toModern(p.getPistonState()), Direction.from3DDataValue(p.getFacing().getIndex()), p.isExtending(), p.shouldPistonHeadBeRendered(),
                    p.getProgress(partialTick), p.getOffsetX(partialTick), p.getOffsetY(partialTick), p.getOffsetZ(partialTick), 0.25F);
        }
    }

    /** A piston without the game's piston properties (an old mod's block). */
    public static boolean isOldBase(BlockState moved) {
        return !moved.isAir() && !(moved.hasProperty(PistonBaseBlock.EXTENDED) && moved.hasProperty(PistonBaseBlock.FACING));
    }

    /** The piston without its head: the extended state of the game's piston or of an old mod's, or the state as it is. */
    public static BlockState extended(BlockState moved) {
        if (!isOldBase(moved)) return moved.isAir() ? moved : moved.setValue(PistonBaseBlock.EXTENDED, true);
        if (moved.getBlock() instanceof LegacyBlockAdapter a && a.legacy() instanceof legacyconnector.v1_7_10.net.minecraft.block.BlockPistonBase) {
            return a.stateForMeta(LegacyBlockAdapter.metaOf(moved) | 8);
        }
        if (moved.getBlock() instanceof Legacy1122Block b && b.legacy() instanceof legacyconnector.v1_12_2.net.minecraft.block.BlockPistonBase) {
            var state = StatesBridge1122.toLegacy(moved);
            var property = legacyconnector.v1_12_2.net.minecraft.block.BlockPistonBase.EXTENDED;
            if (state.getPropertyKeys().contains(property)) return StatesBridge1122.toModern(state.withProperty(property, true));
        }
        return moved;
    }

    public static boolean sticky(BlockState moved) {
        if (moved.is(Blocks.STICKY_PISTON)) return true;
        if (moved.getBlock() instanceof LegacyBlockAdapter a) return a.legacy() instanceof legacyconnector.v1_7_10.net.minecraft.block.BlockPistonBase p && p.mcc$sticky();
        return moved.getBlock() instanceof Legacy1122Block b && b.legacy() instanceof legacyconnector.v1_12_2.net.minecraft.block.BlockPistonBase p && p.mcc$sticky();
    }

    public static void draw(PistonMovingBlockEntity be, Move move, PoseStack pose, MultiBufferSource buffers, int overlay) {
        if (move == null || be.getLevel() == null || move.moved.isAir() || move.progress >= 1.0F) return;
        Direction way = move.extending ? move.facing : move.facing.getOpposite();
        BlockPos from = be.getBlockPos().relative(way.getOpposite()); // lit where it comes from, as the game's
        ModelBlockRenderer.enableCaching();
        pose.pushPose();
        try {
            pose.translate(move.x, move.y, move.z);
            if (move.source && !move.extending) {
                BlockState head = Blocks.PISTON_HEAD.defaultBlockState().setValue(PistonHeadBlock.TYPE, sticky(move.moved) ? PistonType.STICKY : PistonType.DEFAULT)
                        .setValue(PistonHeadBlock.FACING, move.facing).setValue(PistonHeadBlock.SHORT, move.progress >= 0.5F);
                block(be, from, head, pose, buffers, false, overlay);
                pose.translate(-move.x, -move.y, -move.z);
                block(be, from.relative(way), extended(move.moved), pose, buffers, true, overlay);
            } else {
                BlockState state = move.moved.is(Blocks.PISTON_HEAD) ? move.moved.setValue(PistonHeadBlock.SHORT, move.progress <= move.shortUntil) : move.moved;
                block(be, from, state, pose, buffers, false, overlay);
            }
        } finally {
            pose.popPose();
            ModelBlockRenderer.clearCache();
        }
    }

    private static void block(PistonMovingBlockEntity be, BlockPos pos, BlockState state, PoseStack pose, MultiBufferSource buffers, boolean checkSides, int overlay) {
        net.neoforged.neoforge.client.ClientHooks.renderPistonMovedBlocks(pos, state, pose, buffers, be.getLevel(), checkSides, overlay, Minecraft.getInstance().getBlockRenderer());
    }
}
