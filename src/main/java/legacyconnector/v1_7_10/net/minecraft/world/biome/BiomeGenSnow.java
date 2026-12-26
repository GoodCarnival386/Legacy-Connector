package legacyconnector.v1_7_10.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenAbstractTree;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenIcePath;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenIceSpike;

/** The ice plains and ice mountains (1.7.10 {@code BiomeGenSnow}): no animals, spruces; with spikes, snow blocks for ground, ice spikes and packed ice. */
public class BiomeGenSnow extends BiomeGenBase {
    private final boolean field_150615_aC;
    private final WorldGenIceSpike field_150616_aD = new WorldGenIceSpike();
    private final WorldGenIcePath field_150617_aE = new WorldGenIcePath(4);

    /** 1.6.4 and older. */
    public BiomeGenSnow(int id) {
        this(id, false);
    }

    public BiomeGenSnow(int id, boolean spikes) {
        super(id);
        this.field_150615_aC = spikes;
        if (spikes) this.topBlock = Blocks.snow;
        this.spawnableCreatureList.clear();
    }

    @Override
    public void decorate(World world, Random rand, int chunkX, int chunkZ) {
        if (field_150615_aC && mcc$byClass(world)) {
            for (int i = 0; i < 3; i++) {
                int x = chunkX + rand.nextInt(16) + 8, z = chunkZ + rand.nextInt(16) + 8;
                field_150616_aD.generate(world, rand, x, world.getHeightValue(x, z), z);
            }
            for (int i = 0; i < 2; i++) {
                int x = chunkX + rand.nextInt(16) + 8, z = chunkZ + rand.nextInt(16) + 8;
                field_150617_aE.generate(world, rand, x, world.getHeightValue(x, z), z);
            }
        }
        super.decorate(world, rand, chunkX, chunkZ);
    }

    @Override
    public WorldGenAbstractTree func_150567_a(Random rand) {
        return org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaTrees1710.snow();
    }

    @Override
    public BiomeGenBase createMutation() {
        BiomeGenBase spikes = new BiomeGenSnow(this.biomeID + 128, true).func_150557_a(13828095, true).setBiomeName(this.biomeName + " Spikes").setEnableSnow()
                .setTemperatureRainfall(0.0F, 0.5F);
        spikes.rootHeight = this.rootHeight + 0.3F;
        spikes.heightVariation = this.heightVariation + 0.4F;
        return spikes;
    }
}
