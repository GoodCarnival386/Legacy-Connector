package legacyconnector.v1_12_2.net.minecraft.world.gen.feature;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.worldgen.OriginalTrees;
import org.kylebeep.legacyconnector.v1_12_2.bridge.StatesBridge1122;

/** The small oak, the jungle tree and both birches of 1.12.2, block for block and random number for random number as the original grew them. */
class SmallTrees1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static IBlockState old(String name, int meta) {
        var block = switch (name) {
            case "farmland" -> Blocks.FARMLAND;
            case "dirt" -> Blocks.DIRT;
            case "stone" -> Blocks.STONE;
            case "log" -> Blocks.LOG;
            case "leaves" -> Blocks.LEAVES;
            case "vine" -> Blocks.VINE;
            case "cocoa" -> Blocks.COCOA;
            default -> throw new AssertionError(name);
        };
        return block.getStateFromMeta(meta);
    }

    private static BlockState modern(String name, int meta) {
        return StatesBridge1122.toModern(old(name, meta));
    }

    private static World world(Map<net.minecraft.core.BlockPos, BlockState> blocks) {
        return new World(OriginalTrees.level(blocks)) {
            @Override
            public boolean setBlockState(BlockPos pos, IBlockState state, int flags) {
                return mcc$setModernState(pos, StatesBridge1122.toModern(state), flags);
            }

            @Override
            public boolean mcc$setModernState(BlockPos pos, BlockState state, int flags) {
                blocks.put(new net.minecraft.core.BlockPos(pos.getX(), pos.getY(), pos.getZ()), state);
                return true;
            }
        };
    }

    @Test
    void asTheOriginalGrewThem() {
        var trees = OriginalTrees.of("1.12.2");
        assertEquals(24, trees.size());
        for (var tree : trees) {
            WorldGenAbstractTree generator = switch (tree.kind()) {
                case "oak" -> new WorldGenTrees(false);
                case "jungle" -> new WorldGenTrees(false, tree.minHeight(), Blocks.LOG.getStateFromMeta(3), Blocks.LEAVES.getStateFromMeta(3), true);
                case "birch" -> new WorldGenBirchTree(false, false);
                default -> new WorldGenBirchTree(false, true);
            };
            var blocks = tree.world(SmallTrees1122Test::modern);
            Random random = new Random(tree.seed());
            var at = tree.at();
            assertEquals(tree.grew(), generator.generate(world(blocks), random, new BlockPos(at.getX(), at.getY(), at.getZ())), tree.toString());
            assertEquals(tree.grown(SmallTrees1122Test::modern), OriginalTrees.comparable(blocks), tree.toString());
            assertEquals(tree.next(), random.nextLong(), tree.toString());
        }
    }
}
