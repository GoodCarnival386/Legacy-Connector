package legacyconnector.v1_7_10.net.minecraft.world.gen.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testmod1710.Broken1710;

/** 1.7.10's nether fortresses, for a mod's dimension or generator; the numbers were read from the original's bytecode. */
class Fortress1710Test {
    private static final StructureBoundingBox ALL = new StructureBoundingBox(-64, -64, -64, 64, 128, 64);

    @BeforeAll
    static void game() {
        org.kylebeep.legacyconnector.GameForTests.entities();
    }

    private static class Bridges extends MapGenNetherBridge {
        Bridges(long seed) {
            this.rand = new Random(seed);
            this.worldObj = new Broken1710.Yard() {
                @Override
                public long getSeed() {
                    return seed;
                }
            };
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
            for (Object o : start.getComponents()) counts.merge(o.getClass(), 1, Integer::sum);
            limits.forEach((kind, limit) -> assertTrue(counts.getOrDefault(kind, 0) <= limit, kind.getSimpleName() + " " + counts));
            pieces += start.getComponents().size();
        }
        assertTrue(pieces > 12 * 10, "" + pieces);
    }

    @Test
    void itIsSavedAndReadBack() {
        StructureStart start = new Bridges(3).getStructureStart(4, 4);
        var saved = start.func_143021_a(4, 4);
        assertEquals("Fortress", saved.getString("id"));
        StructureStart read = MapGenStructureIO.func_143035_a(saved, new Broken1710.Yard());
        assertEquals(start.getComponents().size(), read.getComponents().size());
        for (int i = 0; i < start.getComponents().size(); i++) {
            assertEquals(((StructureComponent) start.getComponents().get(i)).func_143010_b().toString(),
                    ((StructureComponent) read.getComponents().get(i)).func_143010_b().toString());
        }
    }

    /** A world of air (the yard is stone where nothing was set). */
    private static Broken1710.Yard empty() {
        return new Broken1710.Yard() {
            @Override
            public Block getBlock(int x, int y, int z) {
                Block block = super.getBlock(x, y, z);
                return block == Blocks.stone ? Blocks.air : block;
            }
        };
    }

    @Test
    void aBridgeStandsOnItsPillars() {
        Broken1710.Yard yard = empty();
        var bridge = new StructureNetherBridgePieces.Straight(1, new Random(1), new StructureBoundingBox(0, 40, 0, 4, 49, 18), 0);
        assertTrue(bridge.addComponentParts(yard, new Random(1), ALL));
        assertSame(Blocks.nether_brick, yard.getBlock(2, 44, 9));
        assertSame(Blocks.air, yard.getBlock(2, 42, 9));
        assertSame(Blocks.nether_brick, yard.getBlock(2, 20, 1));
        assertSame(Blocks.nether_brick, yard.getBlock(2, 20, 17));
        assertSame(Blocks.air, yard.getBlock(2, 20, 9));
        assertSame(Blocks.nether_brick_fence, yard.getBlock(0, 43, 4));
    }

    @Test
    void theWartRoomHasItsWartAndItsStairs() {
        Broken1710.Yard yard = new Broken1710.Yard();
        var room = new StructureNetherBridgePieces.NetherStalkRoom(1, new Random(1), new StructureBoundingBox(0, 40, 0, 12, 53, 12), 0);
        assertTrue(room.addComponentParts(yard, new Random(1), ALL));
        for (int z = 4; z <= 8; z++) {
            assertSame(Blocks.soul_sand, yard.getBlock(3, 44, z));
            assertSame(Blocks.nether_wart, yard.getBlock(9, 45, z));
        }
        for (int step = 0; step <= 6; step++) assertSame(Blocks.nether_brick_stairs, yard.getBlock(6, 45 + step, 4 + step));
    }

    @Test
    void theGamesOwnGeneratorLeavesTheNetherToTheModernGame() {
        MapGenNetherBridge plain = new MapGenNetherBridge();
        assertNull(plain.getStructureStart(4, 4));
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) assertFalse(plain.canSpawnStructureAtCoords(x, z));
    }
}
