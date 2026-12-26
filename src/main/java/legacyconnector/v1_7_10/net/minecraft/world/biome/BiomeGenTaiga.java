package legacyconnector.v1_7_10.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** The taigas (1.7.10 {@code BiomeGenTaiga}): type 0 the taiga, 1 the mega taiga, 2 the mega spruce taiga; mods extend it for their own. */
public class BiomeGenTaiga extends BiomeGenBase {
    private final int field_150644_aH;

    /** 1.6.4 and older. */
    public BiomeGenTaiga(int id) {
        this(id, 0);
    }

    public BiomeGenTaiga(int id, int type) {
        super(id);
        this.field_150644_aH = type;
        this.theBiomeDecorator.treesPerChunk = 10;
        this.theBiomeDecorator.grassPerChunk = type == 1 || type == 2 ? 7 : 1;
        this.theBiomeDecorator.deadBushPerChunk = type == 1 || type == 2 ? 1 : 0;
        this.theBiomeDecorator.mushroomsPerChunk = type == 1 || type == 2 ? 3 : 1;
        this.spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityWolf.class, 8, 4, 4));
    }

    /** Spruces and pines, with giant ones in the mega taigas. */
    @Override
    public legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenAbstractTree func_150567_a(java.util.Random rand) {
        return org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaTrees1710.taiga(field_150644_aH, rand);
    }

    /** Ferns, four patches in five. */
    @Override
    public legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenerator getRandomWorldGenForGrass(Random rand) {
        return new legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenTallGrass(Blocks.tallgrass, rand.nextInt(5) > 0 ? 2 : 1);
    }

    /** Mossy boulders in the mega taigas, large ferns in all. */
    @Override
    public void decorate(World world, Random rand, int chunkX, int chunkZ) {
        if ((field_150644_aH == 1 || field_150644_aH == 2) && mcc$byClass(world)) {
            var boulder = new legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenBlockBlob(Blocks.mossy_cobblestone, 0);
            int count = rand.nextInt(3);
            for (int i = 0; i < count; i++) {
                int x = chunkX + rand.nextInt(16) + 8, z = chunkZ + rand.nextInt(16) + 8;
                boulder.generate(world, rand, x, world.getHeightValue(x, z), z);
            }
        }
        if (mcc$own(world)) mcc$doublePlants(world, rand, chunkX, chunkZ, 3, 7);
        super.decorate(world, rand, chunkX, chunkZ);
    }

    /** The mega taigas: coarse dirt and podzol among the grass, by the surface noise. */
    @Override
    public void genTerrainBlocks(World world, Random rand, Block[] blocks, byte[] meta, int x, int z, double noise) {
        if (field_150644_aH != 1 && field_150644_aH != 2) genBiomeTerrain(world, rand, blocks, meta, x, z, noise);
        else if (noise > 1.75D) mcc$terrain(world, rand, blocks, meta, x, z, noise, Blocks.dirt, 1, Blocks.dirt);
        else if (noise > -0.95D) mcc$terrain(world, rand, blocks, meta, x, z, noise, Blocks.dirt, 2, Blocks.dirt);
        else mcc$terrain(world, rand, blocks, meta, x, z, noise, Blocks.grass, 0, Blocks.dirt);
    }

    @Override
    public BiomeGenBase createMutation() {
        if (this.biomeID != megaTaiga.biomeID) return super.createMutation();
        return new BiomeGenTaiga(this.biomeID + 128, 2).func_150557_a(5858897, true).setBiomeName("Mega Spruce Taiga").func_76733_a(5159473)
                .setTemperatureRainfall(0.25F, 0.8F).setHeight(new Height(this.rootHeight, this.heightVariation));
    }
}
