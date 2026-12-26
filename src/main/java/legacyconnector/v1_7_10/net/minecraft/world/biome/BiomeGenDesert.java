package legacyconnector.v1_7_10.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** The desert: sand over sand, no trees or animals, dead bushes, reeds and cacti (mods extend it for their own deserts). */
public class BiomeGenDesert extends BiomeGenBase {
    public BiomeGenDesert(int id) {
        super(id);
        this.spawnableCreatureList.clear();
        this.topBlock = Blocks.sand;
        this.fillerBlock = Blocks.sand;
        this.theBiomeDecorator.treesPerChunk = -999;
        this.theBiomeDecorator.deadBushPerChunk = 2;
        this.theBiomeDecorator.reedsPerChunk = 50;
        this.theBiomeDecorator.cactiPerChunk = 10;
    }

    /** Rarely a well. */
    @Override
    public void decorate(World world, Random rand, int chunkX, int chunkZ) {
        boolean here = mcc$own(world); // before the decorator, whose pass ends the modern biome's turn
        super.decorate(world, rand, chunkX, chunkZ);
        if (!here || rand.nextInt(1000) != 0) return;
        int x = chunkX + rand.nextInt(16) + 8, z = chunkZ + rand.nextInt(16) + 8;
        new legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenDesertWells().generate(world, rand, x, world.getHeightValue(x, z) + 1, z);
    }
}
