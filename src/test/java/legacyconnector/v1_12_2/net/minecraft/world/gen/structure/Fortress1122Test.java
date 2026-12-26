package legacyconnector.v1_12_2.net.minecraft.world.gen.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.init.Biomes;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testmod1122.Cavern1122;

/** 1.12.2's nether fortresses, for a mod's dimension or generator; the numbers were read from the original's bytecode. */
class Fortress1122Test {
    private static final StructureBoundingBox ALL = new StructureBoundingBox(-64, -64, -64, 64, 128, 64);

    @BeforeAll
    static void game() {
        org.kylebeep.legacyconnector.GameForTests.entities();
    }

    private static class Bridges extends MapGenNetherBridge {
        Bridges(long seed) {
            this.rand = new Random(seed);
            this.world = new Cavern1122(seed);
        }
    }

    @Test
    void aThirdOfTheFieldsOfSixteenChunksHaveOne() {
        Bridges bridges = new Bridges(7);
        int found = 0;
        for (int fx = 0; fx < 20; fx++) {
            for (int fz = 0; fz < 20; fz++) {
                int here = 0;
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        if (!bridges.canSpawnStructureAtCoords(fx * 16 + x, fz * 16 + z)) continue;
                        here++;
                        assertTrue(x >= 4 && x < 12 && z >= 4 && z < 12);
                    }
                }
                assertTrue(here <= 1);
                found += here;
            }
        }
        assertTrue(found > 60 && found < 210, "" + found);
    }

    @Test
    void itKeepsToTheLimitsOfItsPieces() {
        Map<Class<?>, Integer> limits = Map.of(StructureNetherBridgePieces.Throne.class, 2, StructureNetherBridgePieces.Entrance.class, 1,
                StructureNetherBridgePieces.Stairs.class, 3, StructureNetherBridgePieces.Crossing.class, 4, StructureNetherBridgePieces.Crossing3.class, 4,
                StructureNetherBridgePieces.NetherStalkRoom.class, 2, StructureNetherBridgePieces.Corridor4.class, 2);
        int pieces = 0;
        for (long seed = 0; seed < 12; seed++) {
            StructureStart start = new Bridges(seed).getStructureStart(20, -20);
            assertInstanceOf(StructureNetherBridgePieces.Start.class, start.getComponents().get(0));
            assertTrue(start.getBoundingBox().minY >= 48);
            Map<Class<?>, Integer> counts = new HashMap<>();
            for (StructureComponent piece : start.getComponents()) counts.merge(piece.getClass(), 1, Integer::sum);
            limits.forEach((kind, limit) -> assertTrue(counts.getOrDefault(kind, 0) <= limit, kind.getSimpleName() + " " + counts));
            pieces += start.getComponents().size();
        }
        assertTrue(pieces > 12 * 10, "" + pieces);
    }

    @Test
    void itIsSavedAndReadBack() {
        Mineshaft1122Test.sameAfterReading(new Bridges(3).getStructureStart(4, 4), "Fortress");
    }

    private static Block at(World world, int x, int y, int z) {
        return world.getBlockState(new BlockPos(x, y, z)).getBlock();
    }

    @Test
    void aBridgeStandsOnItsPillars() {
        Cavern1122 world = new Cavern1122(1);
        var bridge = new StructureNetherBridgePieces.Straight(1, new Random(1), new StructureBoundingBox(0, 40, 0, 4, 49, 18), EnumFacing.SOUTH);
        assertTrue(bridge.addComponentParts(world, new Random(1), ALL));
        assertSame(Blocks.NETHER_BRICK, at(world, 2, 44, 9));
        assertSame(Blocks.AIR, at(world, 2, 42, 9));
        assertSame(Blocks.NETHER_BRICK, at(world, 2, 20, 1));
        assertSame(Blocks.NETHER_BRICK, at(world, 2, 20, 17));
        assertSame(Blocks.AIR, at(world, 2, 20, 9));
        assertSame(Blocks.NETHER_BRICK_FENCE, at(world, 0, 43, 4));
    }

    @Test
    void theWartRoomHasItsWartAndItsStairs() {
        Cavern1122 world = new Cavern1122(1, Biomes.HELL, Blocks.STONE.getDefaultState());
        var room = new StructureNetherBridgePieces.NetherStalkRoom(1, new Random(1), new StructureBoundingBox(0, 40, 0, 12, 53, 12), EnumFacing.SOUTH);
        assertTrue(room.addComponentParts(world, new Random(1), ALL));
        for (int z = 4; z <= 8; z++) {
            assertSame(Blocks.SOUL_SAND, at(world, 3, 44, z));
            assertSame(Blocks.NETHER_WART, at(world, 9, 45, z));
        }
        for (int step = 0; step <= 6; step++) assertSame(Blocks.NETHER_BRICK_STAIRS, at(world, 6, 45 + step, 4 + step));
    }

    @Test
    void theGamesOwnGeneratorLeavesTheNetherToTheModernGame() {
        MapGenNetherBridge plain = new MapGenNetherBridge();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) assertFalse(plain.canSpawnStructureAtCoords(x, z));
    }
}
