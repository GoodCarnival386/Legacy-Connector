package legacyconnector.v1_12_2.net.minecraft.world.gen;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.EnumCreatureType;
import legacyconnector.v1_12_2.net.minecraft.init.Biomes;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.ChunkPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.Chunk;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.ChunkPrimer;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenDungeons;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenLakes;
import legacyconnector.v1_12_2.net.minecraft.world.gen.structure.MapGenMineshaft;
import legacyconnector.v1_12_2.net.minecraft.world.gen.structure.MapGenScatteredFeature;
import legacyconnector.v1_12_2.net.minecraft.world.gen.structure.MapGenStronghold;
import legacyconnector.v1_12_2.net.minecraft.world.gen.structure.MapGenStructure;
import legacyconnector.v1_12_2.net.minecraft.world.gen.structure.MapGenVillage;
import legacyconnector.v1_12_2.net.minecraft.world.gen.structure.StructureOceanMonument;
import legacyconnector.v1_12_2.net.minecraftforge.event.ForgeEventFactory;

/**
 * 1.12.2's superflat generator from a flat preset ({@code version;layers;biome;features}, see {@link FlatGeneratorInfo}): the layers, the structures
 * the preset names, lakes, dungeons and the biome's decoration. The biomes are those of the world's own provider, as in the original.
 */
public class ChunkGeneratorFlat implements IChunkGenerator {
    private final World world;
    private final Random random;
    private final IBlockState[] cachedBlockIDs = new IBlockState[256];
    private final FlatGeneratorInfo flatWorldGenInfo;
    /** The structure generators the preset names, keyed as {@code /locate} asks for them. */
    private final Map<String, MapGenStructure> structureGenerators = new HashMap<>();
    /** Private in 1.12.2 too, and read by generators built on this one (Just Enough Dimensions' copies them in its constructor). */
    private final boolean hasDecoration;
    private final boolean hasDungeons;
    private WorldGenLakes waterLakeGenerator;
    private WorldGenLakes lavaLakeGenerator;

    public ChunkGeneratorFlat(World worldIn, long seed, boolean generateStructures, String flatGeneratorSettings) {
        this.world = worldIn;
        this.random = new Random(seed);
        this.flatWorldGenInfo = FlatGeneratorInfo.createFlatGeneratorFromString(flatGeneratorSettings);
        Map<String, Map<String, String>> features = this.flatWorldGenInfo.getWorldFeatures();
        if (generateStructures) {
            if (features.containsKey("village")) {
                Map<String, String> village = features.get("village");
                if (!village.containsKey("size")) village.put("size", "1");
                this.structureGenerators.put("Village", new MapGenVillage(village));
            }
            if (features.containsKey("biome_1")) this.structureGenerators.put("Temple", new MapGenScatteredFeature(features.get("biome_1")));
            if (features.containsKey("mineshaft")) this.structureGenerators.put("Mineshaft", new MapGenMineshaft(features.get("mineshaft")));
            if (features.containsKey("stronghold")) this.structureGenerators.put("Stronghold", new MapGenStronghold(features.get("stronghold")));
            if (features.containsKey("oceanmonument")) this.structureGenerators.put("Monument", new StructureOceanMonument(features.get("oceanmonument")));
        }
        if (features.containsKey("lake")) this.waterLakeGenerator = new WorldGenLakes(Blocks.WATER);
        if (features.containsKey("lava_lake")) this.lavaLakeGenerator = new WorldGenLakes(Blocks.LAVA);
        this.hasDungeons = features.containsKey("dungeon");
        int sea = 0;
        int air = 0;
        boolean empty = true;
        for (FlatLayerInfo layer : this.flatWorldGenInfo.getFlatLayers()) {
            IBlockState state = layer.getLayerMaterial();
            boolean isAir = state.getBlock() == Blocks.AIR;
            if (isAir) {
                air += layer.getLayerCount();
                continue;
            }
            for (int y = layer.getMinY(); y < layer.getMinY() + layer.getLayerCount(); ++y) {
                empty = false;
                this.cachedBlockIDs[y] = state;
            }
            sea += layer.getLayerCount() + air;
            air = 0;
        }
        if (worldIn != null) worldIn.setSeaLevel(sea);
        this.hasDecoration = (!empty || this.flatWorldGenInfo.getBiome() == Biome.getIdForBiome(Biomes.VOID)) && features.containsKey("decoration");
    }

    @Override
    public Chunk generateChunk(int x, int z) {
        ChunkPrimer primer = new ChunkPrimer();
        for (int y = 0; y < this.cachedBlockIDs.length; ++y) {
            IBlockState state = this.cachedBlockIDs[y];
            if (state == null) continue;
            for (int i = 0; i < 16; ++i) {
                for (int j = 0; j < 16; ++j) primer.setBlockState(i, y, j, state);
            }
        }
        mcc$layOut(x, z, primer);
        Chunk chunk = new Chunk(this.world, primer, x, z);
        Biome[] biomes = this.world.getBiomeProvider().getBiomes(null, x * 16, z * 16, 16, 16);
        byte[] ids = chunk.getBiomeArray();
        for (int i = 0; i < ids.length && i < biomes.length; ++i) ids[i] = (byte) Biome.getIdForBiome(biomes[i]);
        chunk.generateSkylightMap();
        return chunk;
    }

    /** Lays out what starts near a chunk. A generator that fails takes neither the terrain nor the others along. */
    private void mcc$layOut(int x, int z, ChunkPrimer primer) {
        for (MapGenStructure structure : this.structureGenerators.values()) {
            try {
                structure.generate(this.world, x, z, primer);
            } catch (RuntimeException | LinkageError e) {
                ChunkGeneratorOverworld.mcc$failed("structures (flat)", x, z, e);
            }
        }
    }

    @Override
    public void populate(int x, int z) {
        try {
            mcc$populate(x, z);
        } catch (RuntimeException | LinkageError e) {
            ChunkGeneratorOverworld.mcc$failed("populate (flat)", x, z, e);
        }
    }

    private void mcc$populate(int x, int z) {
        BlockPos pos = new BlockPos(x * 16, 0, z * 16);
        Biome biome = this.world.getBiome(new BlockPos(x * 16 + 16, 0, z * 16 + 16));
        boolean village = false;
        this.random.setSeed(this.world.getSeed());
        long k = this.random.nextLong() / 2L * 2L + 1L;
        long l = this.random.nextLong() / 2L * 2L + 1L;
        this.random.setSeed((long) x * k + (long) z * l ^ this.world.getSeed());
        ChunkPos chunk = new ChunkPos(x, z);
        ForgeEventFactory.onChunkPopulate(true, this, this.world, this.random, x, z, village);
        for (MapGenStructure structure : this.structureGenerators.values()) {
            try {
                boolean built = structure.generateStructure(this.world, this.random, chunk);
                if (structure instanceof MapGenVillage) village |= built;
            } catch (RuntimeException | LinkageError e) {
                ChunkGeneratorOverworld.mcc$failed("structure pieces (flat)", x, z, e);
            }
        }
        if (this.waterLakeGenerator != null && !village && this.random.nextInt(4) == 0) {
            this.waterLakeGenerator.generate(this.world, this.random, pos.add(this.random.nextInt(16) + 8, this.random.nextInt(256), this.random.nextInt(16) + 8));
        }
        if (this.lavaLakeGenerator != null && !village && this.random.nextInt(8) == 0) {
            BlockPos at = pos.add(this.random.nextInt(16) + 8, this.random.nextInt(this.random.nextInt(248) + 8), this.random.nextInt(16) + 8);
            if (at.getY() < this.world.getSeaLevel() || this.random.nextInt(10) == 0) this.lavaLakeGenerator.generate(this.world, this.random, at);
        }
        if (this.hasDungeons) {
            for (int i = 0; i < 8; ++i) {
                new WorldGenDungeons().generate(this.world, this.random, pos.add(this.random.nextInt(16) + 8, this.random.nextInt(256), this.random.nextInt(16) + 8));
            }
        }
        if (this.hasDecoration && biome != null) biome.decorate(this.world, this.random, pos);
        ForgeEventFactory.onChunkPopulate(false, this, this.world, this.random, x, z, village);
    }

    @Override
    public boolean generateStructures(Chunk chunkIn, int x, int z) {
        return false;
    }

    @Override
    public List<Biome.SpawnListEntry> getPossibleCreatures(EnumCreatureType creatureType, BlockPos pos) {
        Biome biome = this.world.getBiome(pos);
        return biome == null ? new java.util.ArrayList<>() : biome.getSpawnableList(creatureType);
    }

    @Override
    public BlockPos getNearestStructurePos(World worldIn, String structureName, BlockPos position, boolean findUnexplored) {
        MapGenStructure structure = this.structureGenerators.get(structureName);
        return structure == null ? null : structure.getNearestStructurePos(worldIn, position, findUnexplored);
    }

    @Override
    public boolean isInsideStructure(World worldIn, String structureName, BlockPos pos) {
        MapGenStructure structure = this.structureGenerators.get(structureName);
        return structure != null && structure.isInsideStructure(pos);
    }

    @Override
    public void recreateStructures(Chunk chunkIn, int x, int z) {
        mcc$layOut(x, z, null);
    }
}
