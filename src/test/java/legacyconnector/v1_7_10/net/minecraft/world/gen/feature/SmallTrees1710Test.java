package legacyconnector.v1_7_10.net.minecraft.world.gen.feature;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.worldgen.OriginalTrees;
import org.kylebeep.legacyconnector.v1_7_10.bridge.BlockBridge;

/** The small oak, the jungle tree and both birches of 1.7.10, block for block and random number for random number as the original grew them. */
class SmallTrees1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static BlockState modern(String name, int meta) {
        return BlockBridge.toModern(switch (name) {
            case "farmland" -> Blocks.farmland;
            case "dirt" -> Blocks.dirt;
            case "stone" -> Blocks.stone;
            case "log" -> Blocks.log;
            case "leaves" -> Blocks.leaves;
            case "vine" -> Blocks.vine;
            case "cocoa" -> Blocks.cocoa;
            default -> throw new AssertionError(name);
        }, meta);
    }

    private static World world(Map<BlockPos, BlockState> blocks) {
        return new World(OriginalTrees.level(blocks)) {
            @Override
            public boolean setBlock(int x, int y, int z, Block block, int meta, int flags) {
                blocks.put(new BlockPos(x, y, z), BlockBridge.toModern(block, meta));
                return true;
            }
        };
    }

    @Test
    void asTheOriginalGrewThem() {
        var trees = OriginalTrees.of("1.7.10");
        assertEquals(24, trees.size());
        for (var tree : trees) {
            WorldGenAbstractTree generator = switch (tree.kind()) {
                case "oak" -> new WorldGenTrees(false);
                case "jungle" -> new WorldGenTrees(false, tree.minHeight(), 3, 3, true);
                case "birch" -> new WorldGenForest(false, false);
                default -> new WorldGenForest(false, true);
            };
            var blocks = tree.world(SmallTrees1710Test::modern);
            Random random = new Random(tree.seed());
            var at = tree.at();
            assertEquals(tree.grew(), generator.generate(world(blocks), random, at.getX(), at.getY(), at.getZ()), tree.toString());
            assertEquals(tree.grown(SmallTrees1710Test::modern), OriginalTrees.comparable(blocks), tree.toString());
            assertEquals(tree.next(), random.nextLong(), tree.toString());
        }
    }
}
