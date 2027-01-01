package org.kylebeep.legacyconnector.v1_12_2.bridge;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.core.worldgen.RegionChunks;

/**
 * What a stand-in block (one 1.12.2 never had: a later block of the game, a modern mod's) answers where old mods ask the block itself. The plain
 * {@code Block} answers are "no tool", "no name" and "no power"; the block of the game that it stands for knows better.
 */
public final class LaterAnswers1122 {
    private LaterAnswers1122() {
    }

    /** The modern block of a stand-in; null for every other block. */
    public static net.minecraft.world.level.block.Block of(Block legacy) {
        return legacy instanceof Vanilla1122.StandIn && legacy.mcc$vanilla == null
                && legacy.mcc$modern instanceof net.minecraft.world.level.block.Block modern ? modern : null;
    }

    /** {@code pickaxe}, {@code axe} or {@code shovel} by the block's mineable tag, else null. */
    public static String tool(net.minecraft.world.level.block.Block modern) {
        BlockState state = modern.defaultBlockState();
        if (state.is(BlockTags.MINEABLE_WITH_PICKAXE)) return "pickaxe";
        if (state.is(BlockTags.MINEABLE_WITH_AXE)) return "axe";
        if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) return "shovel";
        return null;
    }

    /** The harvest level of 1.12.2 for a block with a tool: 3 diamond, 2 iron, 1 stone, 0 any; -1 without a tool. */
    public static int level(net.minecraft.world.level.block.Block modern) {
        if (tool(modern) == null) return -1;
        BlockState state = modern.defaultBlockState();
        if (state.is(BlockTags.NEEDS_DIAMOND_TOOL)) return 3;
        if (state.is(BlockTags.NEEDS_IRON_TOOL)) return 2;
        return state.is(BlockTags.NEEDS_STONE_TOOL) ? 1 : 0;
    }
}
