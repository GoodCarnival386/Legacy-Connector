package legacyconnector.v1_12_2.net.minecraft.world.gen.feature;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

/** The small oak, the jungle tree, both birches, the pine, the spruce and the swamp oak of 1.12.2, block for block and random number for random number as the original grew them. */
class OldTrees1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static IBlockState old(String name, int meta) {
        var block = switch (name) {
            case "farmland" -> Blocks.FARMLAND;
            case "dirt" -> Blocks.DIRT;
            case "stone" -> Blocks.STONE;
            case "water" -> Blocks.WATER;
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
        assertEquals(42, trees.size());
        for (var tree : trees) {
            WorldGenAbstractTree generator = switch (tree.kind()) {
                case "oak" -> new WorldGenTrees(false);
                case "jungle" -> new WorldGenTrees(false, tree.minHeight(), Blocks.LOG.getStateFromMeta(3), Blocks.LEAVES.getStateFromMeta(3), true);
                case "birch" -> new WorldGenBirchTree(false, false);
                case "pine" -> new WorldGenTaiga1();
                case "spruce" -> new WorldGenTaiga2(false);
                case "swamp" -> new WorldGenSwamp();
                default -> new WorldGenBirchTree(false, true);
            };
            var blocks = tree.world(OldTrees1122Test::modern);
            Random random = new Random(tree.seed());
            var at = tree.at();
            assertEquals(tree.grew(), generator.generate(world(blocks), random, new BlockPos(at.getX(), at.getY(), at.getZ())), tree.toString());
            assertEquals(tree.grown(OldTrees1122Test::modern), OriginalTrees.comparable(blocks), tree.toString());
            assertEquals(tree.next(), random.nextLong(), tree.toString());
        }
    }

    private static Map<net.minecraft.core.BlockPos, BlockState> floor() {
        Map<net.minecraft.core.BlockPos, BlockState> blocks = new java.util.HashMap<>();
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) blocks.put(new net.minecraft.core.BlockPos(x, 63, z), modern("farmland", 7));
        return blocks;
    }

    /** A mod's tree made from the game's: its own test for room and its own way to set a block are asked. */
    @Test
    void aModsTreeKeepsItsOwnRules() {
        int[] set = new int[1];
        var pine = new WorldGenTaiga1() {
            boolean room;

            @Override
            public boolean isReplaceable(World world, BlockPos pos) {
                return room;
            }

            @Override
            public void setBlockAndNotifyAdequately(World world, BlockPos pos, IBlockState state) {
                set[0]++;
            }
        };
        var blocks = floor();
        assertFalse(pine.generate(world(blocks), new Random(1), new BlockPos(0, 64, 0)));
        pine.room = true;
        assertTrue(pine.generate(world(blocks), new Random(1), new BlockPos(0, 64, 0)));
        assertTrue(set[0] > 10);
        var after = floor();
        after.put(new net.minecraft.core.BlockPos(0, 63, 0), modern("dirt", 0));
        assertEquals(after, blocks);
    }

    /** Forge's default in 1.12.2: air and leaves, nothing else, however small the block is. */
    @Test
    void whatLeavesReplace() {
        var world = world(Map.of());
        BlockPos at = new BlockPos(0, 64, 0);
        for (var block : java.util.List.of(Blocks.AIR, Blocks.LEAVES, Blocks.LEAVES2)) assertTrue(block.canBeReplacedByLeaves(block.getDefaultState(), world, at), block.toString());
        for (var block : java.util.List.of(Blocks.TORCH, Blocks.VINE, Blocks.TALLGRASS, Blocks.SNOW_LAYER, Blocks.STONE_SLAB, Blocks.WATER, Blocks.STONE)) {
            assertFalse(block.canBeReplacedByLeaves(block.getDefaultState(), world, at), block.toString());
        }
    }
}
