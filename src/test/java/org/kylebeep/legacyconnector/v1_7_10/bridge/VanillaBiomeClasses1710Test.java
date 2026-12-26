package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeDecorator;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenHills;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/**
 * The game's own biomes as 1.7.10 made them (read in its constructors): mods ask for the class, the ground and the decorator's numbers to decide where their
 * own things grow. They were plain BiomeGenBase objects with grass on top.
 */
class VanillaBiomeClasses1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.entities();
    }

    /** ids | class | top, its metadata, filler | trees flowers grass deadBush mushrooms reeds cacti | sand sand2 clay lilies bigMushrooms | monsters creatures water cave | flower kinds. */
    private static final String[] ORIGINAL = {
        "0 10 24|Ocean|grass 0 dirt|0 2 1 0 0 0 0|1 3 1 0 0|7 0 1 1|2",
        "1 129|Plains|grass 0 dirt|-999 4 10 0 0 0 0|1 3 1 0 0|7 5 1 1|8",
        "2 17|Desert|sand 0 sand|-999 2 1 2 0 50 10|1 3 1 0 0|7 0 1 1|2",
        "3 131 162|Hills|grass 0 dirt|0 2 1 0 0 0 0|1 3 1 0 0|7 4 1 1|2",
        "20 34|Hills|grass 0 dirt|3 2 1 0 0 0 0|1 3 1 0 0|7 4 1 1|2",
        "4 18|Forest|grass 0 dirt|10 2 2 0 0 0 0|1 3 1 0 0|7 5 1 1|2",
        "132|Forest|grass 0 dirt|6 100 1 0 0 0 0|1 3 1 0 0|7 4 1 1|9",
        "27 28|Forest|grass 0 dirt|10 2 2 0 0 0 0|1 3 1 0 0|7 4 1 1|2",
        "29|Forest|grass 0 dirt|-999 2 2 0 0 0 0|1 3 1 0 0|7 4 1 1|2",
        "5 19 30 31|Taiga|grass 0 dirt|10 2 1 0 1 0 0|1 3 1 0 0|7 5 1 1|2",
        "32 33 160|Taiga|grass 0 dirt|10 2 7 1 3 0 0|1 3 1 0 0|7 5 1 1|2",
        "6|Swamp|grass 0 dirt|2 1 5 1 8 10 0|0 0 1 4 0|8 4 1 1|1",
        "7 11|River|grass 0 dirt|0 2 1 0 0 0 0|1 3 1 0 0|7 0 1 1|2",
        "8|Hell|grass 0 dirt|0 2 1 0 0 0 0|1 3 1 0 0|3 0 0 0|2",
        "9|End|dirt 0 dirt|? ? ? 0 0 0 0|1 3 1 0 0|1 0 0 0|2",
        "12 13|Snow|grass 0 dirt|0 2 1 0 0 0 0|1 3 1 0 0|7 0 1 1|2",
        "140|Snow|snow 0 dirt|0 2 1 0 0 0 0|1 3 1 0 0|7 0 1 1|2",
        "14 15|MushroomIsland|mycelium 0 dirt|-100 -100 -100 0 1 0 0|1 3 1 0 1|0 1 0 1|2",
        "16 26|Beach|sand 0 sand|-999 2 1 0 0 0 0|1 3 1 0 0|7 0 1 1|2",
        "21 22|Jungle|grass 0 dirt|50 4 25 0 0 0 0|1 3 1 0 0|8 5 1 1|2",
        "23|Jungle|grass 0 dirt|2 4 25 0 0 0 0|1 3 1 0 0|7 5 1 1|2",
        "25|StoneBeach|stone 0 stone|-999 2 1 0 0 0 0|1 3 1 0 0|7 0 1 1|2",
        "35 36|Savanna|grass 0 dirt|1 4 20 0 0 0 0|1 3 1 0 0|7 5 1 1|2",
        "163 164|Savanna$Mutated|grass 0 dirt|2 2 5 0 0 0 0|1 3 1 0 0|7 5 1 1|2",
        "37 39 165 167|Mesa|sand 1 stained_hardened_clay|-999 0 1 20 0 3 5|1 3 1 0 0|7 0 1 1|2",
        "38 166|Mesa|sand 1 stained_hardened_clay|5 0 1 20 0 3 5|1 3 1 0 0|7 0 1 1|2",
        "130|Mutated|sand 0 sand|0 2 1 0 0 0 0|1 3 1 0 0|7 0 1 1|2",
        "133 158|Mutated|grass 0 dirt|0 2 1 0 0 0 0|1 3 1 0 0|7 5 1 1|2",
        "134|Mutated|grass 0 dirt|0 2 1 0 0 0 0|1 3 1 0 0|8 4 1 1|2",
        "149|Mutated|grass 0 dirt|0 2 1 0 0 0 0|1 3 1 0 0|8 5 1 1|2",
        "151|Mutated|grass 0 dirt|0 2 1 0 0 0 0|1 3 1 0 0|7 5 1 1|2",
    };

    @Test
    void everyBiomeIsWhatTheGameMadeIt() throws Exception {
        List<String> wrong = new ArrayList<>();
        int seen = 0;
        for (String line : ORIGINAL) {
            String[] part = line.split("[|]");
            for (String id : part[0].split(" ")) {
                seen++;
                BiomeGenBase b = BiomeGenBase.getBiome(Integer.parseInt(id));
                assertNotNull(b, id);
                String is = describe(b), wanted = line.substring(line.indexOf('|') + 1);
                if (part[1].equals("End")) is = is.replaceFirst("[|]-?\\d+ -?\\d+ -?\\d+", "|? ? ?");
                if (!is.equals(wanted)) wrong.add(b.biomeName + " " + id + "\n  is  " + is + "\n  was " + wanted);
            }
        }
        assertEquals(List.of(), wrong);
        assertEquals(40 + 17, seen, "all but the forests' own three variants");
        for (int id : new int[] {155, 156, 157}) assertTrue(BiomeGenBase.getBiome(id) instanceof legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenMutated, "" + id);
    }

    private static String describe(BiomeGenBase b) throws Exception {
        String cls = b.getClass().getName();
        cls = cls.substring(cls.lastIndexOf('.') + 1).substring("BiomeGen".length());
        BiomeDecorator d = b.theBiomeDecorator;
        return cls + "|" + name(b.topBlock) + " " + b.topBlockMetadata + " " + name(b.fillerBlock) + "|" + d.treesPerChunk + " " + d.flowersPerChunk + " " + d.grassPerChunk + " "
                + d.deadBushPerChunk + " " + d.mushroomsPerChunk + " " + d.reedsPerChunk + " " + d.cactiPerChunk + "|" + d.sandPerChunk + " " + d.sandPerChunk2 + " " + d.clayPerChunk
                + " " + d.waterlilyPerChunk + " " + d.bigMushroomsPerChunk + "|" + size(b, "monster") + " " + size(b, "creature") + " " + size(b, "waterCreature") + " "
                + size(b, "ambient") + "|" + b.flowers.size();
    }

    private static int size(BiomeGenBase b, String type) {
        return b.getSpawnableList(legacyconnector.v1_7_10.net.minecraft.entity.EnumCreatureType.valueOf(type)).size();
    }

    private static String name(Block block) throws Exception {
        for (String n : new String[] {"grass", "dirt", "sand", "stone", "snow", "mycelium", "stained_hardened_clay"}) {
            if (Blocks.class.getField(n).get(null) == block) return n;
        }
        return String.valueOf(block);
    }

    @Test
    void aBiomeEqualsItsOwnKind() {
        assertTrue(BiomeGenBase.desert.isEqualTo(BiomeGenBase.desertHills));
        assertFalse(BiomeGenBase.desert.isEqualTo(BiomeGenBase.plains), "all of the game's biomes were one class");
        assertTrue(BiomeGenBase.getBiome(130).isEqualTo(BiomeGenBase.desert), "the mutated desert is a desert");
        assertEquals(BiomeGenBase.TempCategory.OCEAN, BiomeGenBase.frozenOcean.getTempCategory());
        assertSame(BiomeGenBase.getBiome(160), BiomeGenBase.getBiome(161));
        assertEquals(36, BiomeGenBase.explorationBiomesList.size());
    }

    /** The edge of the jungle, also a mod's own one, goes without the ocelot only: chickens came twice in every jungle. */
    @Test
    void theJungleEdgeHasTheJunglesChickens() {
        for (boolean edge : new boolean[] {false, true}) {
            var jungle = new legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenJungle(238, edge);
            BiomeGenBase.getBiomeGenArray()[jungle.biomeID] = null; // the list is every test's
            assertEquals(2, entries(jungle, "creature", "EntityChicken"), "edge " + edge);
            assertEquals(edge ? 0 : 1, entries(jungle, "monster", "EntityOcelot"), "edge " + edge);
        }
    }

    private static long entries(BiomeGenBase biome, String type, String animal) {
        long n = 0;
        for (Object entry : biome.getSpawnableList(legacyconnector.v1_7_10.net.minecraft.entity.EnumCreatureType.valueOf(type))) {
            if (((BiomeGenBase.SpawnListEntry) entry).entityClass.getSimpleName().equals(animal)) n++;
        }
        return n;
    }

    @Test
    void theVariantsHaveTheirHeights() {
        assertEquals(0.1F + 0.1F, BiomeGenBase.getBiome(149).rootHeight, 1e-6);
        assertEquals(0.2F + 0.2F, BiomeGenBase.getBiome(149).heightVariation, 1e-6);
        assertEquals(0.125F + 0.3F, BiomeGenBase.getBiome(140).rootHeight, 1e-6);
        assertEquals(0.125F * 0.5F + 0.3F, BiomeGenBase.getBiome(163).rootHeight, 1e-6);
        assertEquals("Mesa (Bryce)", BiomeGenBase.getBiome(165).biomeName);
        assertEquals("Extreme Hills M", BiomeGenBase.getBiome(131).biomeName);
        assertTrue(BiomeGenBase.getBiome(131) instanceof BiomeGenHills);
    }

    @Test
    void theGamesValuesAreNoEdits() {
        assertTrue(BiomeGenBase.mcc$climateChanges().isEmpty(), BiomeGenBase.mcc$climateChanges().toString());
    }

    @Test
    void hillsHaveBareStoneAndGravelByTheNoise() {
        assertSame(Blocks.stone, top(BiomeGenBase.extremeHills, 1.5D));
        assertSame(Blocks.grass, top(BiomeGenBase.extremeHills, 0.5D));
        assertSame(Blocks.grass, top(BiomeGenBase.extremeHillsPlus, 1.5D), "the wooded hills stay green");
        assertSame(Blocks.gravel, top(BiomeGenBase.getBiome(131), 2.5D));
        assertSame(Blocks.grass, BiomeGenBase.extremeHills.topBlock, "the biome's own field is left alone");
        assertSame(Blocks.sand, top(BiomeGenBase.desert, 0.5D));
    }

    private static Block top(BiomeGenBase biome, double noise) {
        Block[] blocks = new Block[65536];
        for (int y = 0; y < 90; y++) blocks[y] = Blocks.stone;
        biome.genTerrainBlocks(null, new Random(3), blocks, new byte[65536], 0, 0, noise);
        assertNull(blocks[90]);
        return blocks[89];
    }

    /** What the biome's own class does must not change what the constant was: name, climate, height. */
    @Test
    void theConstantsKeepTheirClimate() {
        assertEquals("Plains", BiomeGenBase.plains.biomeName);
        assertEquals(0.25F, BiomeGenBase.taiga.temperature);
        assertEquals(-0.5F, BiomeGenBase.coldTaiga.temperature);
        assertEquals(0.6F, BiomeGenBase.birchForest.temperature);
        assertEquals(1.0F, BiomeGenBase.savannaPlateau.temperature);
        assertEquals(-0.2F, BiomeGenBase.swampland.rootHeight);
        assertEquals(0.1F, BiomeGenBase.jungle.rootHeight);
        assertTrue(BiomeGenBase.mcc$climateChanges().isEmpty(), "the game's own values are no edits of a mod");
        assertSame(Blocks.sand, BiomeGenBase.desert.topBlock);
        assertSame(Blocks.grass, BiomeGenBase.plains.topBlock);
        for (int i = 0; i < 40; i++) assertFalse(BiomeGenBase.getBiome(i).mcc$isModBiome());
    }

    /** 1.6.4 and older had no second argument. */
    @Test
    void theOlderConstructors() {
        BiomeGenBase[] before = BiomeGenBase.getBiomeGenArray().clone();
        try {
            assertNotNull(new legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenHills(200));
            assertNotNull(new legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenSnow(201));
            assertNotNull(new legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenForest(202));
            assertNotNull(new legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenTaiga(203));
            assertNotNull(new legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenJungle(204));
        } finally {
            System.arraycopy(before, 0, BiomeGenBase.getBiomeGenArray(), 0, before.length);
        }
    }
}
