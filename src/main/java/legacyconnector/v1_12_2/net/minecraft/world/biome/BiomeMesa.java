package legacyconnector.v1_12_2.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.BlockColored;
import legacyconnector.v1_12_2.net.minecraft.block.BlockDirt;
import legacyconnector.v1_12_2.net.minecraft.block.BlockSand;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.item.EnumDyeColor;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.ChunkPrimer;
import legacyconnector.v1_12_2.net.minecraft.world.gen.NoiseGeneratorPerlin;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenAbstractTree;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.OreGenEvent;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.TerrainGen;

/** The mesas: layers of coloured clay under red sand, pillars in the bryce, a wooded plateau, gold. */
public class BiomeMesa extends Biome {
    protected static final IBlockState COARSE_DIRT = Blocks.DIRT.getDefaultState().withProperty(BlockDirt.VARIANT, BlockDirt.DirtType.COARSE_DIRT);
    protected static final IBlockState GRASS = Blocks.GRASS.getDefaultState();
    protected static final IBlockState HARDENED_CLAY = Blocks.HARDENED_CLAY.getDefaultState();
    protected static final IBlockState STAINED_HARDENED_CLAY = Blocks.STAINED_HARDENED_CLAY.getDefaultState();
    protected static final IBlockState ORANGE_STAINED_HARDENED_CLAY = STAINED_HARDENED_CLAY.withProperty(BlockColored.COLOR, EnumDyeColor.ORANGE);
    protected static final IBlockState RED_SAND = Blocks.SAND.getDefaultState().withProperty(BlockSand.VARIANT, BlockSand.EnumType.RED_SAND);
    private final boolean brycePillars;
    private final boolean hasForest;

    /** 1.8's {@code BiomeGenMesa(int id, boolean bryce, boolean trees)}: unnamed until the mod's setters name it. */
    public BiomeMesa(int id, boolean bryce, boolean trees) {
        this(bryce, trees, new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeMesa(boolean bryce, boolean trees, BiomeProperties properties) {
        super(properties);
        this.brycePillars = bryce;
        this.hasForest = trees;
        this.spawnableCreatureList.clear();
        this.topBlock = RED_SAND;
        this.fillerBlock = STAINED_HARDENED_CLAY;
        this.decorator.treesPerChunk = trees ? 5 : -999;
        this.decorator.deadBushPerChunk = 20;
        this.decorator.reedsPerChunk = 3;
        this.decorator.cactiPerChunk = 5;
        this.decorator.flowersPerChunk = 0;
    }

    @Override
    public BiomeDecorator createBiomeDecorator() {
        return new Decorator();
    }

    /** Small oaks only. */
    @Override
    public WorldGenAbstractTree getRandomTreeFeature(Random rand) {
        return TREE_FEATURE;
    }

    @Override
    public int getFoliageColorAtPos(BlockPos pos) {
        return getModdedBiomeFoliageColor(10387789);
    }

    @Override
    public int getGrassColorAtPos(BlockPos pos) {
        return getModdedBiomeGrassColor(9470285);
    }

    /** What the surface pass draws from a world's seed: the clay layers by height, the noise that shifts them, and the bryce's two for its pillars. */
    private record Layers(long seed, IBlockState[] clay, NoiseGeneratorPerlin shift, NoiseGeneratorPerlin pillars, NoiseGeneratorPerlin roofs) {
        static Layers of(long seed) {
            IBlockState[] clay = new IBlockState[64];
            java.util.Arrays.fill(clay, HARDENED_CLAY);
            Random rand = new Random(seed);
            NoiseGeneratorPerlin shift = new NoiseGeneratorPerlin(rand, 1);
            for (int i = 0; i < 64; i++) {
                i += rand.nextInt(5) + 1;
                if (i < 64) clay[i] = ORANGE_STAINED_HARDENED_CLAY;
            }
            bands(clay, rand, 1, EnumDyeColor.YELLOW);
            bands(clay, rand, 2, EnumDyeColor.BROWN);
            bands(clay, rand, 1, EnumDyeColor.RED);
            int count = rand.nextInt(3) + 3;
            for (int i = 0, at = 0; i < count; i++) {
                at += rand.nextInt(16) + 4;
                if (at >= 64) continue;
                clay[at] = STAINED_HARDENED_CLAY.withProperty(BlockColored.COLOR, EnumDyeColor.WHITE);
                if (at > 1 && rand.nextBoolean()) clay[at - 1] = STAINED_HARDENED_CLAY.withProperty(BlockColored.COLOR, EnumDyeColor.SILVER);
                if (at < 63 && rand.nextBoolean()) clay[at + 1] = STAINED_HARDENED_CLAY.withProperty(BlockColored.COLOR, EnumDyeColor.SILVER);
            }
            // 1.12.2 seeded these two from the seed it had noted before this world's: 0 in the first world of a session
            Random old = new Random(0L);
            NoiseGeneratorPerlin pillars = new NoiseGeneratorPerlin(old, 4);
            return new Layers(seed, clay, shift, pillars, new NoiseGeneratorPerlin(old, 1));
        }

        private static void bands(IBlockState[] clay, Random rand, int least, EnumDyeColor colour) {
            int count = rand.nextInt(4) + 2;
            for (int i = 0; i < count; i++) {
                int height = rand.nextInt(3) + least, from = rand.nextInt(64);
                for (int j = 0; from + j < 64 && j < height; j++) clay[from + j] = STAINED_HARDENED_CLAY.withProperty(BlockColored.COLOR, colour);
            }
        }

        /** The clay at the place. 1.12.2 asked the noise for x twice. */
        IBlockState at(int x, int y) {
            int moved = (int) Math.round(shift.getValue(x / 512.0D, x / 512.0D) * 2.0D);
            return clay[(y + moved + 64) % 64];
        }
    }

    private volatile Layers mcc$layers;

    /** Layers of coloured clay under red sand; pillars in the bryce, coarse dirt and grass on top of the wooded plateau. */
    @Override
    public void genTerrainBlocks(World worldIn, Random rand, ChunkPrimer chunkPrimerIn, int x, int z, double noiseVal) {
        Layers layers = mcc$layers;
        if (layers == null || layers.seed() != worldIn.getSeed()) mcc$layers = layers = Layers.of(worldIn.getSeed());
        double pillar = 0.0D;
        if (brycePillars) {
            int px = (x & -16) + (z & 15), pz = (z & -16) + (x & 15);
            double d = Math.min(Math.abs(noiseVal), layers.pillars().getValue(px * 0.25D, pz * 0.25D));
            if (d > 0.0D) {
                double roof = Math.abs(layers.roofs().getValue(px * 0.001953125D, pz * 0.001953125D));
                pillar = Math.min(d * d * 2.5D, Math.ceil(roof * 50.0D) + 14.0D) + 64.0D;
            }
        }
        int cx = x & 15, cz = z & 15, sea = worldIn.getSeaLevel();
        IBlockState filler = this.fillerBlock;
        int layer = (int) (noiseVal / 3.0D + 3.0D + rand.nextDouble() * 0.25D);
        boolean plain = Math.cos(noiseVal / 3.0D * Math.PI) > 0.0D;
        int depth = -1, clays = 0;
        boolean sand = false;
        for (int y = 255; y >= 0; y--) {
            if (mcc$air(chunkPrimerIn.getBlockState(cz, y, cx)) && y < (int) pillar) chunkPrimerIn.setBlockState(cz, y, cx, STONE);
            if (y <= rand.nextInt(5)) {
                chunkPrimerIn.setBlockState(cz, y, cx, BEDROCK);
                continue;
            }
            if (clays >= 15 && !brycePillars) continue;
            IBlockState state = chunkPrimerIn.getBlockState(cz, y, cx);
            if (mcc$air(state)) {
                depth = -1;
                continue;
            }
            if (state.getBlock() != Blocks.STONE) continue;
            if (depth == -1) {
                sand = false;
                if (layer <= 0) filler = STONE;
                else if (y >= sea - 4 && y <= sea + 1) filler = this.fillerBlock;
                depth = layer + Math.max(0, y - sea);
                if (y < sea - 1) {
                    chunkPrimerIn.setBlockState(cz, y, cx, filler.getBlock() == Blocks.STAINED_HARDENED_CLAY ? ORANGE_STAINED_HARDENED_CLAY : filler);
                } else if (hasForest && y > 86 + layer * 2) {
                    chunkPrimerIn.setBlockState(cz, y, cx, plain ? COARSE_DIRT : GRASS);
                } else if (y > sea + 3 + layer) {
                    chunkPrimerIn.setBlockState(cz, y, cx, y < 64 || y > 127 ? ORANGE_STAINED_HARDENED_CLAY : plain ? HARDENED_CLAY : layers.at(x, y));
                } else {
                    chunkPrimerIn.setBlockState(cz, y, cx, this.topBlock);
                    sand = true;
                }
            } else if (depth > 0) {
                depth--;
                chunkPrimerIn.setBlockState(cz, y, cx, sand ? ORANGE_STAINED_HARDENED_CLAY : layers.at(x, y));
            }
            clays++;
        }
    }

    private static boolean mcc$air(IBlockState state) {
        return state == null || state.getMaterial() == Material.AIR;
    }

    /** Twenty veins of gold more, up to 80. */
    private static class Decorator extends BiomeDecorator {
        @Override
        protected void generateOres(World worldIn, Random random) {
            super.generateOres(worldIn, random);
            if (TerrainGen.generateOre(worldIn, random, this.goldGen, this.chunkPos, OreGenEvent.GenerateMinable.EventType.GOLD)) genStandardOre1(worldIn, random, 20, this.goldGen, 32, 80);
        }
    }
}
