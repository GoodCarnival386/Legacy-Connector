package legacyconnector.v1_7_10.net.minecraft.world.gen.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.ChunkPosition;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import legacyconnector.v1_7_10.net.minecraft.world.biome.WorldChunkManager;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testmod1710.Broken1710;

/** 1.7.10's mineshafts, for a mod's dimension or generator; the numbers were read from the original's bytecode. */
class Mineshaft1710Test {
    @BeforeAll
    static void game() {
        org.kylebeep.legacyconnector.GameForTests.entities();
    }

    private static class Shafts extends MapGenMineshaft {
        Shafts(long seed) {
            this.rand = new Random(seed);
            this.worldObj = new Broken1710.Yard();
        }
    }

    @Test
    void fourInAThousandChunksAndNoneInTheMiddle() {
        Shafts far = new Shafts(1);
        int found = 0;
        for (int i = 0; i < 50000; i++) {
            if (far.canSpawnStructureAtCoords(500, i)) found++;
        }
        assertTrue(found > 140 && found < 260, "" + found);
        for (int i = 0; i < 5000; i++) assertTrue(!far.canSpawnStructureAtCoords(0, 0));
    }

    @Test
    void itStartsWithTheRoomAndStaysNearIt() {
        Set<Class<?>> kinds = new HashSet<>();
        for (long seed = 0; seed < 12; seed++) {
            StructureStart start = new Shafts(seed).getStructureStart(100, -100);
            var room = assertInstanceOf(StructureMineshaftPieces.Room.class, start.getComponents().get(0));
            assertEquals(1602, room.getBoundingBox().minX);
            assertEquals(-1598, room.getBoundingBox().minZ);
            assertTrue(room.getBoundingBox().getXSize() >= 8 && room.getBoundingBox().getXSize() <= 13);
            List<?> pieces = start.getComponents();
            for (int i = 0; i < pieces.size(); i++) {
                StructureComponent piece = (StructureComponent) pieces.get(i);
                kinds.add(piece.getClass());
                assertTrue(piece.getComponentType() <= 9);
                for (int j = 0; j < i; j++) {
                    assertTrue(!piece.getBoundingBox().intersectsWith(((StructureComponent) pieces.get(j)).getBoundingBox()), "pieces " + i + " and " + j);
                }
            }
        }
        assertEquals(4, kinds.size());
    }

    @Test
    void itIsSavedAndReadBack() {
        StructureStart start = new Shafts(3).getStructureStart(100, 100);
        var saved = start.func_143021_a(100, 100);
        assertEquals("Mineshaft", saved.getString("id"));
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
    void aCorridorHasItsSupportsAndAFloorOverTheVoid() {
        Broken1710.Yard yard = empty();
        var box = new StructureBoundingBox(0, 30, 0, 2, 32, 9);
        var corridor = new StructureMineshaftPieces.Corridor(1, new Random(4), box, 0);
        assertTrue(corridor.addComponentParts(yard, new Random(4), new StructureBoundingBox(-16, -16, 31, 31)));
        for (int z : new int[] {2, 7}) {
            assertSame(Blocks.fence, yard.getBlock(0, 30, z));
            assertSame(Blocks.fence, yard.getBlock(2, 31, z));
            assertSame(Blocks.planks, yard.getBlock(0, 32, z));
            assertSame(Blocks.planks, yard.getBlock(2, 32, z));
        }
        for (int x = 0; x < 3; x++) for (int z = 0; z < 10; z++) assertSame(Blocks.planks, yard.getBlock(x, 29, z));
    }

    /** A world of one biome with a seed. */
    private static Broken1710.Yard world(BiomeGenBase biome) {
        return new Broken1710.Yard() {
            @Override
            public long getSeed() {
                return 42L;
            }

            @Override
            public Random setRandomSeed(int x, int z, int salt) {
                return new Random(x * 341873128712L + z * 132897987541L + getSeed() + salt);
            }

            @Override
            public WorldChunkManager getWorldChunkManager() {
                return new WorldChunkManager() {
                    @Override
                    public BiomeGenBase getBiomeGenAt(int x, int z) {
                        return biome;
                    }

                    @Override
                    public ChunkPosition findBiomePosition(int x, int z, int range, List biomes, Random random) {
                        return null;
                    }
                };
            }
        };
    }

    @Test
    void threeStrongholdsStandAroundTheMiddle() {
        class Holds extends MapGenStronghold {
            Holds() {
                this.worldObj = world(BiomeGenBase.plains);
            }
        }
        Holds holds = new Holds();
        int found = 0;
        for (int x = -80; x <= 80; x++) {
            for (int z = -80; z <= 80; z++) {
                if (!holds.canSpawnStructureAtCoords(x, z)) continue;
                found++;
                double away = Math.sqrt(x * x + z * z);
                assertTrue(away > 39 && away < 73, "" + away);
            }
        }
        assertEquals(3, found);
        assertEquals(3, holds.getCoordList().size());
    }

    @Test
    void oneTempleInEveryFieldOfThirtyTwoChunksOfDesert() {
        class Temples extends MapGenScatteredFeature {
            Temples(BiomeGenBase biome) {
                this.worldObj = world(biome);
            }

            int count() {
                int found = 0;
                for (int x = -64; x < 64; x++) for (int z = -64; z < 64; z++) if (canSpawnStructureAtCoords(x, z)) found++;
                return found;
            }
        }
        assertEquals(16, new Temples(BiomeGenBase.desert).count());
        assertEquals(0, new Temples(BiomeGenBase.plains).count());
    }

    @Test
    void theGamesOwnGeneratorLeavesTheOverworldToTheModernGame() {
        var plain = new MapGenMineshaft();
        assertNull(plain.getStructureStart(100, 100));
        for (int i = 0; i < 100; i++) assertTrue(!plain.canSpawnStructureAtCoords(500, i));
        assertTrue(!new MapGenStronghold().canSpawnStructureAtCoords(40, 0));
        assertTrue(!new MapGenScatteredFeature().canSpawnStructureAtCoords(4, 4));
    }
}
