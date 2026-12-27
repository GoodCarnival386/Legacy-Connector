package legacyconnector.vb1_7_3.net.minecraft.world.gen.chunk;

import java.util.Random;

import legacyconnector.vb1_7_3.net.minecraft.block.SandBlock;
import legacyconnector.vb1_7_3.net.minecraft.block.material.Material;
import legacyconnector.vb1_7_3.net.minecraft.client.gui.screen.LoadingDisplay;
import legacyconnector.vb1_7_3.net.minecraft.util.math.noise.OctavePerlinNoiseSampler;
import legacyconnector.vb1_7_3.net.minecraft.world.World;
import legacyconnector.vb1_7_3.net.minecraft.world.biome.Biome;
import legacyconnector.vb1_7_3.net.minecraft.world.chunk.Chunk;
import legacyconnector.vb1_7_3.net.minecraft.world.chunk.ChunkSource;
import legacyconnector.vb1_7_3.net.minecraft.world.gen.carver.Carver;
import legacyconnector.vb1_7_3.net.minecraft.world.gen.carver.CaveCarver;
import legacyconnector.vb1_7_3.net.minecraft.world.gen.feature.*;

/**
 * Beta 1.7.3 {@code ChunkProviderSky}: floating islands of stone under grass with the overworld's ores, trees and flowers. The game had it
 * without a way in; mods open it, or put it in place of another dimension's terrain.
 */
public class SkyChunkGenerator implements ChunkSource {
    private static final int ACROSS = 3, HIGH = 33;

    private final Random random;
    private final OctavePerlinNoiseSampler minLimitPerlinNoise;
    private final OctavePerlinNoiseSampler maxLimitPerlinNoise;
    private final OctavePerlinNoiseSampler perlinNoise1;
    private final OctavePerlinNoiseSampler perlinNoise3;
    public OctavePerlinNoiseSampler floatingIslandScale;
    public OctavePerlinNoiseSampler floatingIslandNoise;
    public OctavePerlinNoiseSampler forestNoise;
    private final World world;
    private final Carver cave = new CaveCarver();
    private double[] heightMap;
    private double[] depthBuffer = new double[256];
    private Biome[] biomes;
    private double[] temperatures;
    double[] perlinNoiseBuffer, minLimitPerlinNoiseBuffer, maxLimitPerlinNoiseBuffer;

    public SkyChunkGenerator(World world, long seed) {
        this.world = world;
        random = new Random(seed);
        // each takes its tables from the same random, so the order counts, also for the one whose noise the original never used
        minLimitPerlinNoise = new OctavePerlinNoiseSampler(random, 16);
        maxLimitPerlinNoise = new OctavePerlinNoiseSampler(random, 16);
        perlinNoise1 = new OctavePerlinNoiseSampler(random, 8);
        new OctavePerlinNoiseSampler(random, 4);
        perlinNoise3 = new OctavePerlinNoiseSampler(random, 4);
        floatingIslandScale = new OctavePerlinNoiseSampler(random, 10);
        floatingIslandNoise = new OctavePerlinNoiseSampler(random, 16);
        forestNoise = new OctavePerlinNoiseSampler(random, 8);
    }

    /** The raw stone: a density every 8 by 4 by 8 blocks, straight lines between them. */
    public void buildTerrain(int chunkX, int chunkZ, byte[] blocks, Biome[] biomes, double[] temperatures) {
        heightMap = densities(heightMap, chunkX * 2, chunkZ * 2);
        for (int cellX = 0; cellX < 2; cellX++) for (int cellZ = 0; cellZ < 2; cellZ++) for (int cellY = 0; cellY < 32; cellY++) {
            double d00 = density(cellX, cellZ, cellY), d01 = density(cellX, cellZ + 1, cellY);
            double d10 = density(cellX + 1, cellZ, cellY), d11 = density(cellX + 1, cellZ + 1, cellY);
            double up00 = (density(cellX, cellZ, cellY + 1) - d00) * 0.25D, up01 = (density(cellX, cellZ + 1, cellY + 1) - d01) * 0.25D;
            double up10 = (density(cellX + 1, cellZ, cellY + 1) - d10) * 0.25D, up11 = (density(cellX + 1, cellZ + 1, cellY + 1) - d11) * 0.25D;
            for (int y = 0; y < 4; y++) {
                double near = d00, far = d01;
                double nearStep = (d10 - d00) * 0.125D, farStep = (d11 - d01) * 0.125D;
                for (int x = 0; x < 8; x++) {
                    int index = x + cellX * 8 << 11 | cellZ * 8 << 7 | cellY * 4 + y;
                    double value = near, step = (far - near) * 0.125D;
                    for (int z = 0; z < 8; z++) {
                        blocks[index] = (byte) (value > 0.0D ? 1 : 0);
                        index += 128;
                        value += step;
                    }
                    near += nearStep;
                    far += farStep;
                }
                d00 += up00;
                d01 += up01;
                d10 += up10;
                d11 += up11;
            }
        }
    }

    private double density(int x, int z, int y) {
        return heightMap[(x * ACROSS + z) * HIGH + y];
    }

    private double[] densities(double[] out, int x, int z) {
        if (out == null) out = new double[ACROSS * HIGH * ACROSS];
        double across = 684.412D * 2.0D, up = 684.412D;
        perlinNoiseBuffer = perlinNoise1.create(perlinNoiseBuffer, x, 0, z, ACROSS, HIGH, ACROSS, across / 80.0D, up / 160.0D, across / 80.0D);
        minLimitPerlinNoiseBuffer = minLimitPerlinNoise.create(minLimitPerlinNoiseBuffer, x, 0, z, ACROSS, HIGH, ACROSS, across, up, across);
        maxLimitPerlinNoiseBuffer = maxLimitPerlinNoise.create(maxLimitPerlinNoiseBuffer, x, 0, z, ACROSS, HIGH, ACROSS, across, up, across);
        int index = 0;
        for (int column = 0; column < ACROSS * ACROSS; column++) for (int y = 0; y < HIGH; y++, index++) {
            double low = minLimitPerlinNoiseBuffer[index] / 512.0D, high = maxLimitPerlinNoiseBuffer[index] / 512.0D;
            double mix = (perlinNoiseBuffer[index] / 10.0D + 1.0D) / 2.0D;
            double value = (mix < 0.0D ? low : mix > 1.0D ? high : low + (high - low) * mix) - 8.0D;
            // thinned out over the upper 32 layers and the lowest 8, which leaves islands in the air
            if (y > HIGH - 32) {
                double fade = (y - (HIGH - 32)) / 31.0F;
                value = value * (1.0D - fade) + -30.0D * fade;
            }
            if (y < 8) {
                double fade = (8 - y) / 7.0F;
                value = value * (1.0D - fade) + -30.0D * fade;
            }
            out[index] = value;
        }
        return out;
    }

    /** Grass and earth over the stone, from the top of each column down. */
    public void buildSurfaces(int chunkX, int chunkZ, byte[] blocks, Biome[] biomes) {
        double scale = 0.03125D;
        depthBuffer = perlinNoise3.create(depthBuffer, chunkX * 16, chunkZ * 16, 0.0D, 16, 16, 1, scale * 2.0D, scale * 2.0D, scale * 2.0D);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            Biome biome = biomes[x + z * 16];
            int depth = (int) (depthBuffer[x + z * 16] / 3.0D + 3.0D + random.nextDouble() * 0.25D);
            int left = -1;
            byte top = biome.topBlockId, soil = biome.soilBlockId;
            for (int y = 127; y >= 0; y--) {
                int index = (z * 16 + x) * 128 + y;
                if (blocks[index] == 0) {
                    left = -1;
                } else if (blocks[index] == 1) {
                    if (left == -1) {
                        if (depth <= 0) {
                            top = 0;
                            soil = 1;
                        }
                        left = depth;
                        blocks[index] = top;
                    } else if (left > 0) {
                        left--;
                        blocks[index] = soil;
                        if (left == 0 && soil == 12) {
                            left = random.nextInt(4);
                            soil = 24;
                        }
                    }
                }
            }
        }
    }

    @Override
    public Chunk loadChunk(int x, int z) {
        return getChunk(x, z);
    }

    @Override
    public Chunk getChunk(int x, int z) {
        random.setSeed(x * 341873128712L + z * 132897987541L);
        byte[] blocks = new byte[32768];
        Chunk chunk = new Chunk(world, blocks, x, z);
        biomes = world.getBiomeSource().getBiomesInArea(biomes, x * 16, z * 16, 16, 16);
        buildTerrain(x, z, blocks, biomes, world.getBiomeSource().temperatureMap);
        buildSurfaces(x, z, blocks, biomes);
        cave.carve(this, world, x, z, blocks);
        chunk.populateHeightMap();
        return chunk;
    }

    @Override
    public boolean isChunkLoaded(int x, int z) {
        return true;
    }

    @Override
    public void decorate(ChunkSource source, int chunkX, int chunkZ) {
        SandBlock.fallInstantly = true;
        try {
            decorate(chunkX * 16, chunkZ * 16, chunkX, chunkZ);
        } finally {
            SandBlock.fallInstantly = false;
        }
    }

    private void decorate(int x, int z, int chunkX, int chunkZ) {
        Biome biome = world.getBiomeSource().getBiome(x + 16, z + 16);
        random.setSeed(world.getSeed());
        long saltX = random.nextLong() / 2L * 2L + 1L, saltZ = random.nextLong() / 2L * 2L + 1L;
        random.setSeed(chunkX * saltX + chunkZ * saltZ ^ world.getSeed());
        if (random.nextInt(4) == 0) place(new LakeFeature(9), x, 128, z);
        if (random.nextInt(8) == 0) {
            int px = x + random.nextInt(16) + 8, py = random.nextInt(random.nextInt(120) + 8), pz = z + random.nextInt(16) + 8;
            if (py < 64 || random.nextInt(10) == 0) new LakeFeature(11).generate(world, random, px, py, pz);
        }
        for (int i = 0; i < 8; i++) place(new DungeonFeature(), x, 128, z);
        for (int i = 0; i < 10; i++) vein(new ClayOreFeature(32), x, 128, z);
        for (int i = 0; i < 20; i++) vein(new OreFeature(3, 32), x, 128, z);
        for (int i = 0; i < 10; i++) vein(new OreFeature(13, 32), x, 128, z);
        for (int i = 0; i < 20; i++) vein(new OreFeature(16, 16), x, 128, z);
        for (int i = 0; i < 20; i++) vein(new OreFeature(15, 8), x, 64, z);
        for (int i = 0; i < 2; i++) vein(new OreFeature(14, 8), x, 32, z);
        for (int i = 0; i < 8; i++) vein(new OreFeature(73, 7), x, 16, z);
        vein(new OreFeature(56, 7), x, 16, z);
        int lapisX = x + random.nextInt(16), lapisY = random.nextInt(16) + random.nextInt(16), lapisZ = z + random.nextInt(16);
        new OreFeature(21, 6).generate(world, random, lapisX, lapisY, lapisZ);

        int forest = (int) ((forestNoise.sample(x * 0.5D, z * 0.5D) / 8.0D + random.nextDouble() * 4.0D + 4.0D) / 3.0D);
        int trees = random.nextInt(10) == 0 ? 1 : 0;
        if (biome == Biome.FOREST || biome == Biome.RAINFOREST || biome == Biome.TAIGA) trees += forest + 5;
        if (biome == Biome.SEASONAL_FOREST) trees += forest + 2;
        if (biome == Biome.DESERT || biome == Biome.TUNDRA || biome == Biome.PLAINS) trees -= 20;
        for (int i = 0; i < trees; i++) {
            int px = x + random.nextInt(16) + 8, pz = z + random.nextInt(16) + 8;
            Feature tree = biome.getRandomTreeFeature(random);
            tree.prepare(1.0D, 1.0D, 1.0D);
            tree.generate(world, random, px, world.getTopY(px, pz), pz);
        }

        for (int i = 0; i < 2; i++) place(new PlantPatchFeature(37), x, 128, z);
        if (random.nextInt(2) == 0) place(new PlantPatchFeature(38), x, 128, z);
        if (random.nextInt(4) == 0) place(new PlantPatchFeature(39), x, 128, z);
        if (random.nextInt(8) == 0) place(new PlantPatchFeature(40), x, 128, z);
        for (int i = 0; i < 10; i++) place(new SugarCanePatchFeature(), x, 128, z);
        if (random.nextInt(32) == 0) place(new PumpkinPatchFeature(), x, 128, z);
        if (biome == Biome.DESERT) for (int i = 0; i < 10; i++) place(new CactusPatchFeature(), x, 128, z);
        for (int i = 0; i < 50; i++) {
            int px = x + random.nextInt(16) + 8, py = random.nextInt(random.nextInt(120) + 8), pz = z + random.nextInt(16) + 8;
            new SpringFeature(8).generate(world, random, px, py, pz);
        }
        for (int i = 0; i < 20; i++) {
            int px = x + random.nextInt(16) + 8, py = random.nextInt(random.nextInt(random.nextInt(112) + 8) + 8), pz = z + random.nextInt(16) + 8;
            new SpringFeature(10).generate(world, random, px, py, pz);
        }

        temperatures = world.getBiomeSource().create(temperatures, x + 8, z + 8, 16, 16);
        for (int dx = 0; dx < 16; dx++) for (int dz = 0; dz < 16; dz++) {
            int px = x + 8 + dx, pz = z + 8 + dz, py = world.getTopSolidBlockY(px, pz);
            double temperature = temperatures[dx * 16 + dz] - (py - 64) / 64.0D * 0.3D;
            if (temperature >= 0.5D || py <= 0 || py >= 128 || !world.isAir(px, py, pz)) continue;
            Material below = world.getMaterial(px, py - 1, pz);
            if (below.blocksMovement() && below != Material.ICE) world.setBlock(px, py, pz, 78);
        }
    }

    /** At a random place in the 16 by 16 blocks between the four chunks, below the height. */
    private void place(Feature feature, int x, int height, int z) {
        int px = x + random.nextInt(16) + 8, py = random.nextInt(height), pz = z + random.nextInt(16) + 8;
        feature.generate(world, random, px, py, pz);
    }

    /** Veins add those 8 blocks themselves. */
    private void vein(Feature feature, int x, int height, int z) {
        int px = x + random.nextInt(16), py = random.nextInt(height), pz = z + random.nextInt(16);
        feature.generate(world, random, px, py, pz);
    }

    @Override
    public boolean save(boolean force, LoadingDisplay display) {
        return true;
    }

    @Override
    public boolean tick() {
        return false;
    }

    @Override
    public boolean canSave() {
        return true;
    }

    @Override
    public String getDebugInfo() {
        return "RandomLevelSource";
    }
}
