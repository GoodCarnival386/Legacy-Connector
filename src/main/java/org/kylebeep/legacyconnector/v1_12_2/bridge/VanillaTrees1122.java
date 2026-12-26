package org.kylebeep.legacyconnector.v1_12_2.bridge;

import java.util.Random;
import java.util.function.Supplier;
import legacyconnector.v1_12_2.net.minecraft.block.BlockDoublePlant;
import legacyconnector.v1_12_2.net.minecraft.block.BlockTallGrass;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.biome.BiomeForest;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.*;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.OreGenEvent;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.TerrainGen;

/**
 * What 1.12.2's own biome classes grow besides their decorator's counts: the next tree ({@code getRandomTreeFeature}) and the extras of their
 * {@code decorate}. A class of its own, so that the biome classes can load before the generators and their blocks.
 */
public final class VanillaTrees1122 {
    private static final WorldGenBirchTree BIRCH = new WorldGenBirchTree(false, false), TALL_BIRCH = new WorldGenBirchTree(false, true);
    private static final WorldGenCanopyTree DARK_OAK = new WorldGenCanopyTree(false);
    private static final WorldGenTaiga1 PINE = new WorldGenTaiga1();
    private static final WorldGenTaiga2 SPRUCE = new WorldGenTaiga2(false);
    private static final WorldGenMegaPineTree MEGA_PINE = new WorldGenMegaPineTree(false, false), MEGA_SPRUCE = new WorldGenMegaPineTree(false, true);
    private static final WorldGenSavannaTree ACACIA = new WorldGenSavannaTree(false);

    private VanillaTrees1122() {}

    public static WorldGenAbstractTree hills(Random rand, Supplier<WorldGenAbstractTree> plain) {
        return rand.nextInt(3) > 0 ? SPRUCE : plain.get();
    }

    public static WorldGenAbstractTree snow() {
        return SPRUCE;
    }

    public static WorldGenAbstractTree birch(boolean tall) {
        return tall ? TALL_BIRCH : BIRCH;
    }

    public static WorldGenAbstractTree savanna(Random rand, WorldGenAbstractTree oak) {
        return rand.nextInt(5) > 0 ? ACACIA : oak;
    }

    public static WorldGenAbstractTree forest(BiomeForest.Type type, Random rand, WorldGenAbstractTree oak) {
        if (type == BiomeForest.Type.ROOFED && rand.nextInt(3) > 0) return DARK_OAK;
        return type == BiomeForest.Type.BIRCH || rand.nextInt(5) == 0 ? BIRCH : oak;
    }

    public static WorldGenAbstractTree taiga(boolean mega, boolean spruce, Random rand) {
        if (mega && rand.nextInt(3) == 0) return spruce || rand.nextInt(13) == 0 ? MEGA_SPRUCE : MEGA_PINE;
        return rand.nextInt(3) == 0 ? PINE : SPRUCE;
    }

    @SuppressWarnings("deprecation")
    public static WorldGenAbstractTree jungle(boolean edge, Random rand, WorldGenAbstractTree big) {
        if (rand.nextInt(10) == 0) return big;
        var log = Blocks.LOG.getStateFromMeta(3);
        // bit 4: leaves that do not decay by a check at once
        if (rand.nextInt(2) == 0) return new WorldGenShrub(log, Blocks.LEAVES.getStateFromMeta(4));
        var leaves = Blocks.LEAVES.getStateFromMeta(3 | 4);
        if (!edge && rand.nextInt(3) == 0) return new WorldGenMegaJungle(false, 10, 20, log, leaves);
        return new WorldGenTrees(false, 4 + rand.nextInt(7), log, leaves, true);
    }

    public static WorldGenerator grass(boolean fern) {
        return new WorldGenTallGrass(fern ? BlockTallGrass.EnumType.FERN : BlockTallGrass.EnumType.GRASS);
    }

    private static BlockPos somewhere(World world, Random rand, BlockPos pos) {
        int x = rand.nextInt(16) + 8, z = rand.nextInt(16) + 8;
        int top = world.getHeight(pos.add(x, 0, z)).getY() * 2;
        return pos.add(x, top <= 0 ? 0 : rand.nextInt(top), z);
    }

    public static void melonsAndVines(World world, Random rand, BlockPos pos) {
        new WorldGenMelon().generate(world, rand, somewhere(world, rand, pos));
        var vines = new WorldGenVines();
        for (int i = 0; i < 50; i++) vines.generate(world, rand, pos.add(rand.nextInt(16) + 8, 128, rand.nextInt(16) + 8));
    }

    public static void boulders(World world, Random rand, BlockPos pos) {
        var boulder = new WorldGenBlockBlob(Blocks.MOSSY_COBBLESTONE, 0);
        for (int i = rand.nextInt(3); i > 0; i--) boulder.generate(world, rand, world.getHeight(pos.add(rand.nextInt(16) + 8, 0, rand.nextInt(16) + 8)));
    }

    public static void tallFerns(World world, Random rand, BlockPos pos, WorldGenDoublePlant plants) {
        plants.setPlantType(BlockDoublePlant.EnumPlantType.FERN);
        for (int i = 0; i < 7; i++) {
            int x = rand.nextInt(16) + 8, z = rand.nextInt(16) + 8;
            plants.generate(world, rand, pos.add(x, rand.nextInt(Math.max(1, world.getHeight(pos.add(x, 0, z)).getY() + 32)), z));
        }
    }

    public static void ice(World world, Random rand, BlockPos pos) {
        var spike = new WorldGenIceSpike();
        for (int i = 0; i < 3; i++) spike.generate(world, rand, world.getHeight(pos.add(rand.nextInt(16) + 8, 0, rand.nextInt(16) + 8)));
        var path = new WorldGenIcePath(4);
        for (int i = 0; i < 2; i++) path.generate(world, rand, world.getHeight(pos.add(rand.nextInt(16) + 8, 0, rand.nextInt(16) + 8)));
    }

    /** Single emeralds in the stone and nests of silverfish. */
    public static void hillsOres(World world, Random rand, BlockPos pos) {
        var emeralds = new Emeralds();
        if (TerrainGen.generateOre(world, rand, emeralds, pos, OreGenEvent.GenerateMinable.EventType.EMERALD)) emeralds.generate(world, rand, pos);
        var nest = new WorldGenMinable(Blocks.MONSTER_EGG.getDefaultState(), 9);
        for (int i = 0; i < 7; i++) {
            BlockPos at = pos.add(rand.nextInt(16), rand.nextInt(64), rand.nextInt(16));
            if (TerrainGen.generateOre(world, rand, nest, at, OreGenEvent.GenerateMinable.EventType.SILVERFISH)) nest.generate(world, rand, at);
        }
    }

    private static final class Emeralds extends WorldGenerator {
        @Override
        public boolean generate(World world, Random rand, BlockPos pos) {
            for (int i = 3 + rand.nextInt(6); i > 0; i--) {
                BlockPos at = pos.add(rand.nextInt(16) + 8, rand.nextInt(28) + 4, rand.nextInt(16) + 8);
                if (world.getBlockState(at).getBlock() == Blocks.STONE) world.setBlockState(at, Blocks.EMERALD_ORE.getDefaultState(), 2);
            }
            return true;
        }
    }
}
