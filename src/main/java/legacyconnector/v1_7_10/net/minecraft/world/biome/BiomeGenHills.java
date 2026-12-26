package legacyconnector.v1_7_10.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenAbstractTree;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenMinable;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenTaiga2;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenerator;

/**
 * The extreme hills (1.7.10 {@code BiomeGenHills}): spruces among the oaks, emerald ore and silverfish stone, bare stone where the surface noise is high;
 * the mutated ones ({@link #mutateHills}) have gravel slopes. Mods extend it, and ask for it by class.
 */
public class BiomeGenHills extends BiomeGenBase {
    private final WorldGenerator theWorldGenerator = new WorldGenMinable(Blocks.monster_egg, 8);
    private final WorldGenTaiga2 field_150634_aD = new WorldGenTaiga2(false);
    private final int field_150635_aE = 0;
    private final int field_150636_aF = 1;
    private final int field_150637_aG = 2;
    private int field_150638_aH = field_150635_aE;

    /** 1.6.4 and older. */
    public BiomeGenHills(int id) {
        this(id, false);
    }

    public BiomeGenHills(int id, boolean wooded) {
        super(id);
        if (wooded) {
            this.theBiomeDecorator.treesPerChunk = 3;
            this.field_150638_aH = field_150636_aF;
        }
    }

    @Override
    public WorldGenAbstractTree func_150567_a(Random rand) {
        return rand.nextInt(3) > 0 ? field_150634_aD : super.func_150567_a(rand);
    }

    @Override
    public void decorate(World world, Random rand, int chunkX, int chunkZ) {
        boolean here = mcc$byClass(world); // before the decorator, whose pass ends the modern biome's turn
        super.decorate(world, rand, chunkX, chunkZ);
        if (!here) return;
        int emeralds = 3 + rand.nextInt(6);
        for (int i = 0; i < emeralds; i++) {
            int x = chunkX + rand.nextInt(16), y = rand.nextInt(28) + 4, z = chunkZ + rand.nextInt(16);
            if (world.getBlock(x, y, z).isReplaceableOreGen(world, x, y, z, Blocks.stone)) world.setBlock(x, y, z, Blocks.emerald_ore, 0, 2);
        }
        for (int i = 0; i < 7; i++) {
            int x = chunkX + rand.nextInt(16), y = rand.nextInt(64), z = chunkZ + rand.nextInt(16);
            theWorldGenerator.generate(world, rand, x, y, z);
        }
    }

    @Override
    public void genTerrainBlocks(World world, Random rand, Block[] blocks, byte[] meta, int x, int z, double noise) {
        Block ground = null;
        if ((noise < -1.0D || noise > 2.0D) && field_150638_aH == field_150637_aG) ground = Blocks.gravel;
        else if (noise > 1.0D && field_150638_aH != field_150636_aF) ground = Blocks.stone;
        mcc$terrain(world, rand, blocks, meta, x, z, noise, ground == null ? Blocks.grass : ground, 0, ground == null ? Blocks.dirt : ground);
    }

    /** Makes this the mutated variant of the given hills. */
    public BiomeGenHills mutateHills(BiomeGenBase base) {
        this.field_150638_aH = field_150637_aG;
        func_150557_a(base.color, true);
        setBiomeName(base.biomeName + " M");
        setHeight(new Height(base.rootHeight, base.heightVariation));
        setTemperatureRainfall(base.temperature, base.rainfall);
        return this;
    }

    @Override
    public BiomeGenBase createMutation() {
        return new BiomeGenHills(this.biomeID + 128, false).mutateHills(this);
    }
}
