package org.kylebeep.legacyconnector.v1_7_10.bridge;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenAbstractTree;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenBigTree;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenCanopyTree;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenForest;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenMegaJungle;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenMegaPineTree;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenSavannaTree;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenShrub;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenTaiga1;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenTaiga2;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenTrees;

/**
 * Which tree a biome class of 1.7.10 grows next ({@code func_150567_a}, with the same draws from the random). A class of its
 * own, so that the biome classes can load before the tree generators and their blocks.
 */
public final class VanillaTrees1710 {
    private static final WorldGenForest BIRCH = new WorldGenForest(false, false);
    private static final WorldGenForest TALL_BIRCH = new WorldGenForest(false, true);
    private static final WorldGenCanopyTree DARK_OAK = new WorldGenCanopyTree(false);
    private static final WorldGenTaiga1 PINE = new WorldGenTaiga1();
    private static final WorldGenTaiga2 SPRUCE = new WorldGenTaiga2(false);
    private static final WorldGenMegaPineTree MEGA_PINE = new WorldGenMegaPineTree(false, false);
    private static final WorldGenMegaPineTree MEGA_SPRUCE = new WorldGenMegaPineTree(false, true);
    private static final WorldGenSavannaTree ACACIA = new WorldGenSavannaTree(false);

    private VanillaTrees1710() {}

    /** The mutated birch forests. */
    public static WorldGenAbstractTree tallBirches(Random rand) {
        return rand.nextBoolean() ? TALL_BIRCH : BIRCH;
    }

    private static WorldGenAbstractTree plain(Random rand, WorldGenTrees trees, WorldGenBigTree big) {
        return rand.nextInt(10) == 0 ? big : trees;
    }

    /** {@code BiomeGenHills}. */
    public static WorldGenAbstractTree hills(Random rand, WorldGenTrees trees, WorldGenBigTree big) {
        return rand.nextInt(3) > 0 ? SPRUCE : plain(rand, trees, big);
    }

    /** {@code BiomeGenSnow}. */
    public static WorldGenAbstractTree snow() {
        return SPRUCE;
    }

    /** {@code BiomeGenSavanna}. */
    public static WorldGenAbstractTree savanna(Random rand, WorldGenTrees trees) {
        return rand.nextInt(5) > 0 ? ACACIA : trees;
    }

    /** {@code BiomeGenForest} of a type: 2 the birch forest, 3 the roofed forest. */
    public static WorldGenAbstractTree forest(int type, Random rand, WorldGenTrees trees) {
        if (type == 3 && rand.nextInt(3) > 0) return DARK_OAK;
        return type == 2 || rand.nextInt(5) == 0 ? BIRCH : trees;
    }

    /** {@code BiomeGenTaiga} of a type: 1 the mega taiga, 2 the mega spruce taiga. */
    public static WorldGenAbstractTree taiga(int type, Random rand) {
        if ((type == 1 || type == 2) && rand.nextInt(3) == 0) return type == 2 || rand.nextInt(13) == 0 ? MEGA_SPRUCE : MEGA_PINE;
        return rand.nextInt(3) == 0 ? PINE : SPRUCE;
    }

    /** {@code BiomeGenJungle}. */
    public static WorldGenAbstractTree jungle(boolean edge, Random rand, WorldGenBigTree big) {
        if (rand.nextInt(10) == 0) return big;
        if (rand.nextInt(2) == 0) return new WorldGenShrub(3, 0);
        if (!edge && rand.nextInt(3) == 0) return new WorldGenMegaJungle(false, 10, 20, 3, 3);
        return new WorldGenTrees(false, 4 + rand.nextInt(7), 3, 3, true);
    }
}
