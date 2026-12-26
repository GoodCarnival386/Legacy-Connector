package legacyconnector.v1_7_10.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.BlockFlower;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenAbstractTree;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenBigMushroom;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenDoublePlant;

/**
 * The forests (1.7.10 {@code BiomeGenForest}): type 0 the forest, 1 the flower forest, 2 the birch forest, 3 the roofed forest (no ordinary trees);
 * mods extend it for their own woods.
 */
public class BiomeGenForest extends BiomeGenBase {
    private final int field_150632_aF;

    /** 1.6.4 and older. */
    public BiomeGenForest(int id) {
        this(id, 0);
    }

    public BiomeGenForest(int id, int type) {
        super(id);
        this.field_150632_aF = type;
        this.theBiomeDecorator.treesPerChunk = 10;
        this.theBiomeDecorator.grassPerChunk = 2;
        if (type == 1) {
            this.theBiomeDecorator.treesPerChunk = 6;
            this.theBiomeDecorator.flowersPerChunk = 100;
            this.theBiomeDecorator.grassPerChunk = 1;
        }
        func_76733_a(5159473);
        setTemperatureRainfall(0.7F, 0.8F);
        if (type == 2) {
            this.field_150609_ah = 353825;
            this.color = 3175492;
            setTemperatureRainfall(0.6F, 0.6F);
        }
        if (type == 0) this.spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityWolf.class, 5, 4, 4));
        if (type == 3) this.theBiomeDecorator.treesPerChunk = -999;
        if (type == 1) {
            this.flowers.clear();
            for (int i = 0; i < BlockFlower.field_149859_a.length; i++) addFlower(Blocks.red_flower, i == 1 ? 0 : i, 10);
        }
    }

    /** The birch forests keep the forest's colour on maps. */
    @Override
    public BiomeGenBase func_150557_a(int color, boolean darkerMap) {
        if (this.field_150632_aF != 2) return super.func_150557_a(color, darkerMap);
        this.field_150609_ah = 353825;
        this.color = color;
        if (darkerMap) this.field_150609_ah = (this.field_150609_ah & 16711422) >> 1;
        return this;
    }

    /** The flower forest: its flowers in bands by the plant noise. */
    @Override
    public String func_150572_a(Random rand, int x, int y, int z) {
        if (this.field_150632_aF != 1) return super.func_150572_a(rand, x, y, z);
        double noise = Math.max(0.0D, Math.min(0.9999D, (1.0D + plantNoise.func_151601_a(x / 48.0D, z / 48.0D)) / 2.0D));
        int i = (int) (noise * BlockFlower.field_149859_a.length);
        return BlockFlower.field_149859_a[i == 1 ? 0 : i];
    }

    /** The roofed forest's dark oaks and big mushrooms, one for every 4 by 4 blocks; lilacs, rose bushes and peonies in every forest. */
    @Override
    public void decorate(World world, Random rand, int chunkX, int chunkZ) {
        if (this.field_150632_aF == 3 && mcc$byClass(world)) {
            for (int i = 0; i < 4; i++) {
                for (int j = 0; j < 4; j++) {
                    int x = chunkX + i * 4 + 1 + 8 + rand.nextInt(3), z = chunkZ + j * 4 + 1 + 8 + rand.nextInt(3);
                    int y = world.getHeightValue(x, z);
                    if (rand.nextInt(20) == 0) {
                        new WorldGenBigMushroom().generate(world, rand, x, y, z);
                        continue;
                    }
                    WorldGenAbstractTree tree = func_150567_a(rand);
                    tree.setScale(1.0D, 1.0D, 1.0D);
                    if (tree.generate(world, rand, x, y, z)) tree.func_150524_b(world, rand, x, y, z);
                }
            }
        }
        if (mcc$own(world)) {
            int patches = rand.nextInt(5) - 3;
            if (this.field_150632_aF == 1) patches += 2;
            WorldGenDoublePlant plants = new WorldGenDoublePlant();
            for (int i = 0; i < patches; i++) {
                int kind = rand.nextInt(3);
                plants.func_150548_a(kind == 0 ? 1 : kind == 1 ? 4 : 5);
                for (int j = 0; j < 5; j++) {
                    int x = chunkX + rand.nextInt(16) + 8, z = chunkZ + rand.nextInt(16) + 8;
                    if (plants.generate(world, rand, x, rand.nextInt(world.getHeightValue(x, z) + 32), z)) break;
                }
            }
        }
        super.decorate(world, rand, chunkX, chunkZ);
    }

    @Override
    public BiomeGenBase createMutation() {
        int id = this.biomeID + 128;
        if (this.biomeID == forest.biomeID) {
            BiomeGenForest flowers = new BiomeGenForest(id, 1);
            flowers.setHeight(new Height(this.rootHeight, this.heightVariation + 0.2F));
            flowers.setBiomeName("Flower Forest");
            flowers.func_150557_a(6976549, true);
            flowers.func_76733_a(8233509);
            return flowers;
        }
        return this.biomeID == birchForest.biomeID || this.biomeID == birchForestHills.biomeID ? new TallBirches(id, this) : new Decorated(id, this);
    }

    /** 1.7.10's {@code BiomeGenForest$1}: the base biome decorates. */
    private static final class Decorated extends BiomeGenMutated {
        Decorated(int id, BiomeGenBase base) {
            super(id, base);
        }

        @Override
        public void decorate(World world, Random rand, int chunkX, int chunkZ) {
            this.baseBiome.decorate(world, rand, chunkX, chunkZ);
        }
    }

    /** 1.7.10's {@code BiomeGenForest$2}: every other birch is a tall one. */
    private static final class TallBirches extends BiomeGenMutated {
        TallBirches(int id, BiomeGenBase base) {
            super(id, base);
        }

        @Override
        public WorldGenAbstractTree func_150567_a(Random rand) {
            return org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaTrees1710.tallBirches(rand);
        }
    }

    /** The dark grass of the roofed forest. */
    static int mcc$roofed(int color) {
        return (color & 16711422) + 2634762 >> 1;
    }

    @Override
    public int getBiomeGrassColor(int x, int y, int z) {
        int color = super.getBiomeGrassColor(x, y, z);
        return this.field_150632_aF == 3 ? mcc$roofed(color) : color;
    }

    @Override
    public String mcc$grassModifier(java.util.function.Predicate<BiomeGenBase> own) {
        return this.field_150632_aF == 3 && !own.test(this) ? "dark_forest" : null;
    }

    /** Oaks and birches, birches alone, or the roofed forest's dark oaks. */
    @Override
    public legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenAbstractTree func_150567_a(java.util.Random rand) {
        return org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaTrees1710.forest(field_150632_aF, rand, worldGeneratorTrees);
    }
}
