package legacyconnector.v1_7_10.net.minecraft.world.biome;

import java.util.ArrayList;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A mutated variant of a biome (Sunflower Plains, Ice Spikes, ...): the base biome's settings under another id. */
public class BiomeGenMutated extends BiomeGenBase {
    public BiomeGenBase baseBiome;

    public BiomeGenMutated(int id, BiomeGenBase base) {
        super(id);
        this.baseBiome = base;
        this.topBlock = base.topBlock;
        this.fillerBlock = base.fillerBlock;
        this.biomeName = base.biomeName + " M";
        func_150557_a(base.color, true);
        this.fillerBlockMetadata = base.fillerBlockMetadata;
        this.rootHeight = base.rootHeight + 0.1F;
        this.heightVariation = base.heightVariation + 0.2F;
        this.temperature = base.temperature;
        this.rainfall = base.rainfall;
        this.waterColorMultiplier = base.waterColorMultiplier;
        this.enableSnow = base.enableSnow;
        this.enableRain = base.enableRain;
        this.spawnableCreatureList = new ArrayList<>(base.spawnableCreatureList);
        this.spawnableMonsterList = new ArrayList<>(base.spawnableMonsterList);
        this.spawnableCaveCreatureList = new ArrayList<>(base.spawnableCaveCreatureList);
        this.spawnableWaterCreatureList = new ArrayList<>(base.spawnableWaterCreatureList);
    }

    /** The base biome's decorator with its numbers, for this biome (its trees). */
    @Override
    public void decorate(World world, Random rand, int chunkX, int chunkZ) {
        this.baseBiome.theBiomeDecorator.decorateChunk(world, rand, this, chunkX, chunkZ);
    }

    @Override
    public void genTerrainBlocks(World world, Random rand, Block[] blocks, byte[] meta, int x, int z, double noise) {
        this.baseBiome.genTerrainBlocks(world, rand, blocks, meta, x, z, noise);
    }

    @Override
    public float getSpawningChance() {
        return this.baseBiome.getSpawningChance();
    }

    @Override
    public Class<? extends BiomeGenBase> getBiomeClass() {
        return this.baseBiome.getBiomeClass();
    }

    @Override
    public boolean isEqualTo(BiomeGenBase other) {
        return this.baseBiome.isEqualTo(other);
    }

    @Override
    public TempCategory getTempCategory() {
        return this.baseBiome.getTempCategory();
    }

    /** The base biome's colour. 1.7.10 passed y in place of z, so it does here. */
    @Override
    public int getBiomeGrassColor(int x, int y, int z) {
        return baseBiome.getBiomeGrassColor(x, y, y);
    }

    @Override
    public int getBiomeFoliageColor(int x, int y, int z) {
        return baseBiome.getBiomeFoliageColor(x, y, y);
    }

    @Override
    public String mcc$grassModifier(java.util.function.Predicate<BiomeGenBase> own) {
        return own.test(this) ? null : baseBiome.mcc$grassModifier(own);
    }

    /** The base biome's trees. */
    @Override
    public legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenAbstractTree func_150567_a(java.util.Random rand) {
        return baseBiome.func_150567_a(rand);
    }
}
