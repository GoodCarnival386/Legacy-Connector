package legacyconnector.v1_12_2.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.BlockLeaves;
import legacyconnector.v1_12_2.net.minecraft.block.BlockOldLeaf;
import legacyconnector.v1_12_2.net.minecraft.block.BlockOldLog;
import legacyconnector.v1_12_2.net.minecraft.block.BlockPlanks;
import legacyconnector.v1_12_2.net.minecraft.block.BlockTallGrass;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityChicken;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityOcelot;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityParrot;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.ChunkPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenAbstractTree;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenMegaJungle;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenMelon;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenShrub;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenTallGrass;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenTrees;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenVines;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenerator;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.DecorateBiomeEvent.Decorate;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.TerrainGen;

/** The jungles: tall trees and shrubs, ferns, vines and melons, ocelots and parrots. */
public class BiomeJungle extends Biome {
    private final boolean isEdge;
    private static final IBlockState JUNGLE_LOG = Blocks.LOG.getDefaultState().withProperty(BlockOldLog.VARIANT, BlockPlanks.EnumType.JUNGLE);
    private static final IBlockState JUNGLE_LEAF = Blocks.LEAVES.getDefaultState().withProperty(BlockOldLeaf.VARIANT, BlockPlanks.EnumType.JUNGLE)
            .withProperty(BlockLeaves.CHECK_DECAY, false);
    private static final IBlockState OAK_LEAF = Blocks.LEAVES.getDefaultState().withProperty(BlockOldLeaf.VARIANT, BlockPlanks.EnumType.OAK)
            .withProperty(BlockLeaves.CHECK_DECAY, false);

    /** 1.8's {@code BiomeGenJungle(int id, boolean isEdge)}: unnamed until the mod's setters name it. */
    public BiomeJungle(int id, boolean isEdge) {
        this(isEdge, new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeJungle(boolean isEdge, BiomeProperties properties) {
        super(properties);
        this.isEdge = isEdge;
        this.decorator.treesPerChunk = isEdge ? 2 : 50;
        this.decorator.grassPerChunk = 25;
        this.decorator.flowersPerChunk = 4;
        if (!isEdge) this.spawnableMonsterList.add(new SpawnListEntry(EntityOcelot.class, 2, 1, 1));
        this.spawnableCreatureList.add(new SpawnListEntry(EntityParrot.class, 40, 1, 2));
        this.spawnableCreatureList.add(new SpawnListEntry(EntityChicken.class, 10, 4, 4));
    }

    @Override
    public WorldGenAbstractTree getRandomTreeFeature(Random rand) {
        if (rand.nextInt(10) == 0) return BIG_TREE_FEATURE;
        if (rand.nextInt(2) == 0) return new WorldGenShrub(JUNGLE_LOG, OAK_LEAF);
        return !isEdge && rand.nextInt(3) == 0 ? new WorldGenMegaJungle(false, 10, 20, JUNGLE_LOG, JUNGLE_LEAF)
                : new WorldGenTrees(false, 4 + rand.nextInt(7), JUNGLE_LOG, JUNGLE_LEAF, true);
    }

    /** A fern one time in four. */
    @Override
    public WorldGenerator getRandomWorldGenForGrass(Random rand) {
        return new WorldGenTallGrass(rand.nextInt(4) == 0 ? BlockTallGrass.EnumType.FERN : BlockTallGrass.EnumType.GRASS);
    }

    @Override
    public void decorate(World worldIn, Random rand, BlockPos pos) {
        super.decorate(worldIn, rand, pos);
        int x = rand.nextInt(16) + 8;
        int z = rand.nextInt(16) + 8;
        int y = rand.nextInt(Math.max(1, worldIn.getHeight(pos.add(x, 0, z)).getY() * 2));
        if (TerrainGen.decorate(worldIn, rand, new ChunkPos(pos), pos.add(x, y, z), Decorate.EventType.PUMPKIN)) new WorldGenMelon().generate(worldIn, rand, pos.add(x, y, z));
        WorldGenVines vines = new WorldGenVines();
        if (!TerrainGen.decorate(worldIn, rand, new ChunkPos(pos), Decorate.EventType.GRASS)) return;
        for (int i = 0; i < 50; ++i) {
            x = rand.nextInt(16) + 8;
            z = rand.nextInt(16) + 8;
            vines.generate(worldIn, rand, pos.add(x, 128, z));
        }
    }
}
