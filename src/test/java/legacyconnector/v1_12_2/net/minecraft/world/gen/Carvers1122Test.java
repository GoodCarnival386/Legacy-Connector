package legacyconnector.v1_12_2.net.minecraft.world.gen;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.init.Biomes;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.level.LevelAccessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** What the 1.12.2 cave and ravine carvers cut through, and the sine they are drawn with. */
@org.junit.jupiter.api.extension.ExtendWith(org.kylebeep.legacyconnector.NumberTablesReset.class)
class Carvers1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static final class OneBiome extends World {
        final Biome biome;

        OneBiome(Biome biome) {
            super((LevelAccessor) null);
            this.biome = biome;
        }

        @Override
        public Biome getBiome(BlockPos pos) {
            return biome;
        }
    }

    private static ChunkPrimer column(IBlockState state) {
        var primer = new ChunkPrimer();
        primer.setBlockState(1, 40, 1, state);
        primer.setBlockState(1, 39, 1, state);
        return primer;
    }

    private static boolean cave(Biome biome, IBlockState state) {
        var caves = new MapGenCaves();
        caves.world = new OneBiome(biome);
        var primer = column(state);
        caves.digBlock(primer, 1, 40, 1, 0, 0, false, state, Blocks.AIR.getDefaultState());
        return primer.getBlockState(1, 40, 1).getBlock() == Blocks.AIR;
    }

    private static boolean ravine(Biome biome, IBlockState state) {
        var ravine = new MapGenRavine();
        ravine.world = new OneBiome(biome);
        var primer = column(state);
        ravine.digBlock(primer, 1, 40, 1, 0, 0, false);
        return primer.getBlockState(1, 40, 1).getBlock() == Blocks.AIR;
    }

    private static Biome wool() {
        Biome biome = new Biome(new Biome.BiomeProperties("wool")) {};
        biome.topBlock = Blocks.WOOL.getStateFromMeta(3);
        biome.fillerBlock = Blocks.WOOL.getStateFromMeta(4);
        return biome;
    }

    @Test
    void aBiomesGroundIsTheBlockWhateverItsState() {
        assertTrue(cave(wool(), Blocks.WOOL.getStateFromMeta(9)));
        assertTrue(ravine(wool(), Blocks.WOOL.getStateFromMeta(9)));
        assertFalse(cave(Biomes.PLAINS, Blocks.WOOL.getStateFromMeta(9)));
        assertFalse(ravine(Biomes.PLAINS, Blocks.WOOL.getStateFromMeta(9)));
    }

    @Test
    void theSurfaceIsPutBackAsTheBlocksDefault() {
        var ravine = new MapGenRavine();
        ravine.world = new OneBiome(wool());
        var primer = column(Blocks.WOOL.getStateFromMeta(9));
        ravine.digBlock(primer, 1, 40, 1, 0, 0, true);
        assertSame(Blocks.WOOL.getDefaultState(), primer.getBlockState(1, 39, 1));
    }

    /** The original compares a block with a block state outside the exception biomes: no carver ever finds the ground there. */
    @Test
    void groundIsOnlyFoundInTheExceptionBiomes() throws ReflectiveOperationException {
        for (Object carver : new Object[] {new MapGenCaves(), new MapGenRavine()}) {
            var asks = carver.getClass().getDeclaredMethod("isTopBlock", ChunkPrimer.class, int.class, int.class, int.class, int.class, int.class);
            asks.setAccessible(true);
            var grass = column(Blocks.GRASS.getDefaultState());
            ((MapGenBase) carver).world = new OneBiome(Biomes.PLAINS);
            assertEquals(false, asks.invoke(carver, grass, 1, 40, 1, 0, 0));
            ((MapGenBase) carver).world = new OneBiome(wool());
            assertEquals(false, asks.invoke(carver, column(Blocks.WOOL.getStateFromMeta(3)), 1, 40, 1, 0, 0));
            ((MapGenBase) carver).world = new OneBiome(Biomes.DESERT);
            assertEquals(true, asks.invoke(carver, grass, 1, 40, 1, 0, 0));
        }
    }

    @Test
    void aRavineLeavesTheSandOfADesert() {
        assertFalse(ravine(Biomes.DESERT, Blocks.SAND.getDefaultState()));
        assertTrue(ravine(Biomes.DESERT, Blocks.DIRT.getDefaultState()));
        assertFalse(ravine(Biomes.MUSHROOM_ISLAND_SHORE, Blocks.MYCELIUM.getDefaultState()));
        assertTrue(cave(Biomes.DESERT, Blocks.SAND.getDefaultState()));
    }

    @Test
    void cavesLeaveGlass() {
        assertFalse(cave(Biomes.PLAINS, Blocks.STAINED_GLASS.getDefaultState()));
        assertTrue(cave(Biomes.PLAINS, Blocks.STAINED_HARDENED_CLAY.getDefaultState()));
    }

    @Test
    void theSineIsTheGamesTable() {
        assertEquals(0F, MathHelper.sin(0.00001F), "65536 steps to the circle");
        assertEquals((float) Math.sin(10430 * Math.PI * 2 / 65536), MathHelper.sin(1F));
        assertEquals(net.minecraft.util.Mth.atan2(0.3, 0.7), MathHelper.atan2(0.3, 0.7));
    }
}
