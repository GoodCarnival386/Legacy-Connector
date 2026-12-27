package org.kylebeep.legacyconnector.v1_7_10.bridge;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelSimulatedReader;
import org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyBlockAdapter;

/**
 * What the game's trees may grow into. 1.7.10 Forge asked the block in the way: {@code isAir}, {@code isLeaves} and, for a leaf,
 * {@code canBeReplacedByLeaves} (a mod's invisible light lets the tree through). 1.21.1 asks tags, which no 1.7.10 mod fills.
 */
public final class TreeBlocks1710 {
    private TreeBlocks1710() {}

    private static final int THROUGH = 1, LEAVES = 2;

    /** Which of the questions a block's class answers itself. */
    private static final ClassValue<Integer> OWN = new ClassValue<>() {
        @Override
        protected Integer computeValue(Class<?> type) {
            int own = 0;
            for (Class<?> c = type; c != null && !c.getName().startsWith("legacyconnector."); c = c.getSuperclass()) {
                if (declares(c, "isAir") || declares(c, "isLeaves")) own |= THROUGH;
                if (declares(c, "canBeReplacedByLeaves")) own |= LEAVES;
            }
            return own;
        }

        private static boolean declares(Class<?> type, String name) {
            return org.kylebeep.legacyconnector.util.OwnMethods.declares(type, name, IBlockAccess.class, int.class, int.class, int.class);
        }
    };

    /** The answer of the hosted block at {@code pos}; null: no 1.7.10 block with one, the game's tags decide. */
    public static Boolean replaceable(LevelSimulatedReader reader, BlockPos pos) {
        if (!(reader instanceof BlockGetter level)) return null;
        var state = level.getBlockState(pos);
        Block block = state.getBlock() instanceof LegacyBlockAdapter ? BlockBridge.legacyBlock(state) : null;
        return block == null || OWN.get(block.getClass()) == 0 ? null : answer(block, BlockAccessView.of(level), pos.getX(), pos.getY(), pos.getZ());
    }

    static Boolean answer(Block block, IBlockAccess world, int x, int y, int z) {
        int own = OWN.get(block.getClass());
        try {
            if ((own & THROUGH) != 0 && (block.isAir(world, x, y, z) || block.isLeaves(world, x, y, z))) return true;
            return (own & LEAVES) != 0 ? (Boolean) block.canBeReplacedByLeaves(world, x, y, z) : null;
        } catch (RuntimeException | LinkageError e) {
            return null; // asked for every leaf of every tree: no log line, the tags decide
        }
    }
}
