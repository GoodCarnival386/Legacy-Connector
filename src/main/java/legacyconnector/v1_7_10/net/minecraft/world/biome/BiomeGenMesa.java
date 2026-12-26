package legacyconnector.v1_7_10.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.gen.NoiseGeneratorPerlin;

/** The mesa (badlands): red sand over stained clay, no animals (mods extend it for their own badlands). */
public class BiomeGenMesa extends BiomeGenBase {
    private final boolean field_150626_aH;
    private final boolean field_150620_aI;

    public BiomeGenMesa(int id, boolean bryce, boolean trees) {
        super(id);
        this.field_150626_aH = bryce;
        this.field_150620_aI = trees;
        setDisableRain();
        setTemperatureRainfall(2.0F, 0.0F);
        this.spawnableCreatureList.clear();
        this.topBlock = Blocks.sand;
        this.topBlockMetadata = 1;
        this.fillerBlock = Blocks.stained_hardened_clay;
        this.theBiomeDecorator.treesPerChunk = trees ? 5 : -999;
        this.theBiomeDecorator.deadBushPerChunk = 20;
        this.theBiomeDecorator.reedsPerChunk = 3;
        this.theBiomeDecorator.cactiPerChunk = 5;
        this.theBiomeDecorator.flowersPerChunk = 0;
    }

    static final int mcc$GRASS = 9470285;
    static final int mcc$FOLIAGE = 10387789;

    /** Fixed colours, without the event. */
    @Override
    public int getBiomeGrassColor(int x, int y, int z) {
        return mcc$GRASS;
    }

    @Override
    public int getBiomeFoliageColor(int x, int y, int z) {
        return mcc$FOLIAGE;
    }

    /** Small oaks only. */
    @Override
    public legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenAbstractTree func_150567_a(java.util.Random rand) {
        return worldGeneratorTrees;
    }

    /** What the surface pass draws from a world's seed: the clay layers by height, the noise that shifts them, and the bryce's two for its pillars. */
    private record Layers(long seed, byte[] clay, NoiseGeneratorPerlin shift, NoiseGeneratorPerlin pillars, NoiseGeneratorPerlin roofs) {
        static Layers of(long seed) {
            byte[] clay = new byte[64];
            java.util.Arrays.fill(clay, (byte) 16);
            Random rand = new Random(seed);
            NoiseGeneratorPerlin shift = new NoiseGeneratorPerlin(rand, 1);
            for (int i = 0; i < 64; i++) {
                i += rand.nextInt(5) + 1;
                if (i < 64) clay[i] = 1;
            }
            bands(clay, rand, 1, 4);
            bands(clay, rand, 2, 12);
            bands(clay, rand, 1, 14);
            int count = rand.nextInt(3) + 3;
            for (int i = 0, at = 0; i < count; i++) {
                at += rand.nextInt(16) + 4;
                if (at >= 64) continue;
                clay[at] = 0;
                if (at > 1 && rand.nextBoolean()) clay[at - 1] = 8;
                if (at < 63 && rand.nextBoolean()) clay[at + 1] = 8;
            }
            // 1.7.10 seeded these two from the seed it had noted before this world's: 0 in the first world of a session
            Random old = new Random(0L);
            NoiseGeneratorPerlin pillars = new NoiseGeneratorPerlin(old, 4);
            return new Layers(seed, clay, shift, pillars, new NoiseGeneratorPerlin(old, 1));
        }

        private static void bands(byte[] clay, Random rand, int least, int colour) {
            int count = rand.nextInt(4) + 2;
            for (int i = 0; i < count; i++) {
                int height = rand.nextInt(3) + least, from = rand.nextInt(64);
                for (int j = 0; from + j < 64 && j < height; j++) clay[from + j] = (byte) colour;
            }
        }

        /** The clay's colour at the place, 16 for plain hardened clay. 1.7.10 asked the noise for x twice. */
        byte at(int x, int y) {
            int moved = (int) Math.round(shift.func_151601_a(x / 512.0D, x / 512.0D) * 2.0D);
            return clay[(y + moved + 64) % 64];
        }
    }

    private volatile Layers mcc$layers;

    /** Layers of coloured clay under red sand; pillars in the bryce, coarse dirt and grass on top of the wooded plateau. */
    @Override
    public void genTerrainBlocks(World world, Random rand, Block[] blocks, byte[] meta, int x, int z, double noise) {
        Layers layers = mcc$layers;
        if (layers == null || layers.seed() != world.getSeed()) mcc$layers = layers = Layers.of(world.getSeed());
        double pillar = 0.0D;
        if (field_150626_aH) {
            int px = (x & -16) + (z & 15), pz = (z & -16) + (x & 15);
            double d = Math.min(Math.abs(noise), layers.pillars().func_151601_a(px * 0.25D, pz * 0.25D));
            if (d > 0.0D) {
                double roof = Math.abs(layers.roofs().func_151601_a(px * 0.001953125D, pz * 0.001953125D));
                pillar = Math.min(d * d * 2.5D, Math.ceil(roof * 50.0D) + 14.0D) + 64.0D;
            }
        }
        int cx = x & 15, cz = z & 15;
        Block filler = this.fillerBlock;
        int layer = (int) (noise / 3.0D + 3.0D + rand.nextDouble() * 0.25D);
        boolean plain = Math.cos(noise / 3.0D * Math.PI) > 0.0D;
        int depth = -1;
        boolean sand = false;
        int height = blocks.length / 256;
        for (int y = Math.min(255, height - 1); y >= 0; y--) {
            int i = (cz * 16 + cx) * height + y;
            if (mcc$air(blocks[i]) && y < (int) pillar) blocks[i] = Blocks.stone;
            if (y <= rand.nextInt(5)) {
                blocks[i] = Blocks.bedrock;
                continue;
            }
            Block b = blocks[i];
            if (mcc$air(b)) {
                depth = -1;
            } else if (b == Blocks.stone) {
                if (depth == -1) {
                    sand = false;
                    if (layer <= 0) filler = Blocks.stone;
                    else if (y >= 59 && y <= 64) filler = this.fillerBlock;
                    depth = layer + Math.max(0, y - 63);
                    if (y < 62) {
                        blocks[i] = filler;
                        if (filler == Blocks.stained_hardened_clay) meta[i] = 1;
                    } else if (field_150620_aI && y > 86 + layer * 2) {
                        blocks[i] = plain ? Blocks.dirt : Blocks.grass;
                        if (plain) meta[i] = 1;
                    } else if (y > 66 + layer) {
                        mcc$clay(blocks, meta, i, y < 64 || y > 127 ? 1 : plain ? 16 : layers.at(x, y));
                    } else {
                        blocks[i] = this.topBlock;
                        meta[i] = (byte) this.topBlockMetadata;
                        sand = true;
                    }
                } else if (depth > 0) {
                    depth--;
                    mcc$clay(blocks, meta, i, sand ? 1 : layers.at(x, y));
                }
            }
        }
    }

    private static boolean mcc$air(Block block) {
        return block == null || block.getMaterial() == legacyconnector.v1_7_10.net.minecraft.block.material.Material.air;
    }

    private static void mcc$clay(Block[] blocks, byte[] meta, int i, int colour) {
        blocks[i] = colour < 16 ? Blocks.stained_hardened_clay : Blocks.hardened_clay;
        if (colour < 16) meta[i] = (byte) colour;
    }

    @Override
    public BiomeGenBase createMutation() {
        boolean bryce = this.biomeID == mesa.biomeID;
        BiomeGenMesa m = new BiomeGenMesa(this.biomeID + 128, bryce, this.field_150620_aI);
        if (!bryce) m.setHeight(height_LowHills);
        m.setBiomeName(this.biomeName + (bryce ? " (Bryce)" : " M"));
        m.func_150557_a(this.color, true);
        return m;
    }
}
