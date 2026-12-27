package legacyconnector.v1_7_10.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.BlockFlower;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** The plains (1.7.10 {@code BiomeGenPlains}): low flat land with a lot of grass and flowers, no trees, horses among the animals (mods extend it for their own plains). */
public class BiomeGenPlains extends BiomeGenBase {
    protected boolean field_150628_aC;

    public BiomeGenPlains(int id) {
        super(id);
        setTemperatureRainfall(0.8F, 0.4F);
        setHeight(height_LowPlains);
        this.spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityHorse.class, 5, 2, 6));
        this.theBiomeDecorator.treesPerChunk = -999;
        this.theBiomeDecorator.flowersPerChunk = 4;
        this.theBiomeDecorator.grassPerChunk = 10;
        this.flowers.clear();
        for (int tulip = 4; tulip <= 7; tulip++) addFlower(Blocks.red_flower, tulip, 3);
        addFlower(Blocks.red_flower, 0, 20);
        addFlower(Blocks.red_flower, 3, 20);
        addFlower(Blocks.red_flower, 8, 20);
        addFlower(Blocks.yellow_flower, 0, 30);
    }

    /** Tulips where the plant noise is low, else poppies, azure bluets, oxeye daisies and dandelions. */
    @Override
    public String func_150572_a(Random rand, int x, int y, int z) {
        String[] red = BlockFlower.field_149859_a;
        if (plantNoise.func_151601_a(x / 200.0D, z / 200.0D) < -0.8D) return red[4 + rand.nextInt(4)];
        if (rand.nextInt(3) <= 0) return BlockFlower.field_149858_b[0];
        int kind = rand.nextInt(3);
        return kind == 0 ? red[0] : kind == 1 ? red[3] : red[8];
    }

    /** Many flowers and little grass, or double tall grass, by the plant noise; sunflowers in the mutated plains. */
    @Override
    public void decorate(World world, Random rand, int chunkX, int chunkZ) {
        if (plantNoise.func_151601_a((chunkX + 8) / 200.0D, (chunkZ + 8) / 200.0D) < -0.8D) {
            this.theBiomeDecorator.flowersPerChunk = 15;
            this.theBiomeDecorator.grassPerChunk = 5;
        } else {
            this.theBiomeDecorator.flowersPerChunk = 4;
            this.theBiomeDecorator.grassPerChunk = 10;
            if (mcc$own(world)) mcc$doublePlants(world, rand, chunkX, chunkZ, 2, 7);
        }
        if (this.field_150628_aC && mcc$byClass(world)) mcc$doublePlants(world, rand, chunkX, chunkZ, 0, 10);
        super.decorate(world, rand, chunkX, chunkZ);
    }

    @Override
    public BiomeGenBase createMutation() {
        BiomeGenPlains sunflowers = new BiomeGenPlains(this.biomeID + 128);
        sunflowers.setBiomeName("Sunflower Plains");
        sunflowers.field_150628_aC = true;
        sunflowers.setColor(9286496);
        sunflowers.field_150609_ah = 14273354;
        return sunflowers;
    }
}
