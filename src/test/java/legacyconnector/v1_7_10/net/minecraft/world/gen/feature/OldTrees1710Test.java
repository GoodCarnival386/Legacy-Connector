package legacyconnector.v1_7_10.net.minecraft.world.gen.feature;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

/** The small oak, the jungle tree, both birches, the pine, the spruce and the swamp oak of 1.7.10, block for block and random number for random number as the original grew them. */
class OldTrees1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static BlockState modern(String name, int meta) {
        return BlockBridge.toModern(switch (name) {
            case "farmland" -> Blocks.farmland;
            case "dirt" -> Blocks.dirt;
            case "stone" -> Blocks.stone;
            case "water" -> Blocks.water;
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
        assertEquals(42, trees.size());
        for (var tree : trees) {
            WorldGenAbstractTree generator = switch (tree.kind()) {
                case "oak" -> new WorldGenTrees(false);
                case "jungle" -> new WorldGenTrees(false, tree.minHeight(), 3, 3, true);
                case "birch" -> new WorldGenForest(false, false);
                case "pine" -> new WorldGenTaiga1();
                case "spruce" -> new WorldGenTaiga2(false);
                case "swamp" -> new WorldGenSwamp();
                default -> new WorldGenForest(false, true);
            };
            var blocks = tree.world(OldTrees1710Test::modern);
            Random random = new Random(tree.seed());
            var at = tree.at();
            assertEquals(tree.grew(), generator.generate(world(blocks), random, at.getX(), at.getY(), at.getZ()), tree.toString());
            assertEquals(tree.grown(OldTrees1710Test::modern), OriginalTrees.comparable(blocks), tree.toString());
            assertEquals(tree.next(), random.nextLong(), tree.toString());
        }
    }

    /** Forge's default in 1.7.10: what was no full block when it was made. Leaves were one at that moment, so no tree overwrites another tree's leaves. */
    @Test
    void whatLeavesReplace() {
        var world = world(Map.of());
        for (var block : java.util.List.of(Blocks.air, Blocks.torch, Blocks.vine, Blocks.tallgrass, Blocks.snow_layer, Blocks.stone_slab, Blocks.water)) {
            assertTrue(block.canBeReplacedByLeaves(world, 0, 64, 0), block.toString());
        }
        for (var block : java.util.List.of(Blocks.leaves, Blocks.leaves2, Blocks.stone, Blocks.log)) assertFalse(block.canBeReplacedByLeaves(world, 0, 64, 0), block.toString());
    }

    /** The same for a mod's block: a leaf made from BlockLeaves is a full block, one that was never opaque is not. */
    @Test
    void whatLeavesReplaceOfAMod() {
        var world = world(Map.of());
        var bush = new Block(legacyconnector.v1_7_10.net.minecraft.block.material.Material.leaves) {
            @Override
            public boolean isOpaqueCube() {
                return false;
            }
        };
        assertTrue(bush.canBeReplacedByLeaves(world, 0, 64, 0));
        assertFalse(new Block(legacyconnector.v1_7_10.net.minecraft.block.material.Material.rock) { }.canBeReplacedByLeaves(world, 0, 64, 0));
    }
}
