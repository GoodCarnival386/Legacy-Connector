package legacyconnector.v1_12_2.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.BlockFlower;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.ChunkPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenAbstractTree;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenBigMushroom;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenBirchTree;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenCanopyTree;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.DecorateBiomeEvent.Decorate;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.TerrainGen;

/** 1.12.2 forest (normal, flower, birch, roofed): dense trees, wolves, and tall flowers in clusters. */
public class BiomeForest extends Biome {
    protected static final WorldGenBirchTree SUPER_BIRCH_TREE = new WorldGenBirchTree(false, true);
    protected static final WorldGenBirchTree BIRCH_TREE = new WorldGenBirchTree(false, false);
    protected static final WorldGenCanopyTree ROOF_TREE = new WorldGenCanopyTree(false);
    protected final Type type;

    /** 1.8's {@code BiomeGenForest(int id, int type)}: 0 forest, 1 flower forest, 2 birch, 3 roofed. */
    public BiomeForest(int id, int type) {
        this(type == 1 ? Type.FLOWER : type == 2 ? Type.BIRCH : type == 3 ? Type.ROOFED : Type.NORMAL, new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeForest(Type typeIn, BiomeProperties properties) {
        super(properties);
        this.type = typeIn == null ? Type.NORMAL : typeIn;
        decorator.treesPerChunk = 10;
        decorator.grassPerChunk = 2;
        if (this.type == Type.FLOWER) {
            decorator.treesPerChunk = 6;
            decorator.flowersPerChunk = 100;
            decorator.grassPerChunk = 1;
            spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityRabbit.class, 4, 2, 3));
        }
        if (this.type == Type.NORMAL) {
            spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityWolf.class, 5, 4, 4));
        }
        if (this.type == Type.ROOFED) decorator.treesPerChunk = -999;
        if (this.type == Type.FLOWER) {
            // every red flower, with a second share of poppies where the blue orchid of the swamps would be
            flowers.clear();
            addFlower(mcc$flower(net.minecraft.world.level.block.Blocks.POPPY), 10);
            addFlower(mcc$flower(net.minecraft.world.level.block.Blocks.POPPY), 10);
            addFlower(mcc$flower(net.minecraft.world.level.block.Blocks.ALLIUM), 10);
            addFlower(mcc$flower(net.minecraft.world.level.block.Blocks.AZURE_BLUET), 10);
            addFlower(mcc$flower(net.minecraft.world.level.block.Blocks.RED_TULIP), 10);
            addFlower(mcc$flower(net.minecraft.world.level.block.Blocks.ORANGE_TULIP), 10);
            addFlower(mcc$flower(net.minecraft.world.level.block.Blocks.WHITE_TULIP), 10);
            addFlower(mcc$flower(net.minecraft.world.level.block.Blocks.PINK_TULIP), 10);
            addFlower(mcc$flower(net.minecraft.world.level.block.Blocks.OXEYE_DAISY), 10);
        }
    }

    /** Places {@code amount} clusters of lilacs, rose bushes or peonies (five tries each) in the chunk at {@code pos}. */
    public void addDoublePlants(World worldIn, Random random, BlockPos pos, int amount) {
        try {
            for (int i = 0; i < amount; ++i) {
                int j = random.nextInt(3);
                DOUBLE_PLANT_GENERATOR.mcc$setPlantType(j == 0 ? "SYRINGA" : j == 1 ? "ROSE" : "PAEONIA");
                for (int k = 0; k < 5; ++k) {
                    int x = random.nextInt(16) + 8;
                    int z = random.nextInt(16) + 8;
                    int top = worldIn.getHeight(pos.add(x, 0, z)).getY() + 32;
                    if (top <= 0) continue;
                    int y = random.nextInt(top);
                    if (DOUBLE_PLANT_GENERATOR.generate(worldIn, random, new BlockPos(pos.getX() + x, y, pos.getZ() + z))) break;
                }
            }
        } catch (RuntimeException e) {
            // world generation must not fail
        }
    }

    @Override
    public WorldGenAbstractTree getRandomTreeFeature(Random rand) {
        if (type == Type.ROOFED && rand.nextInt(3) > 0) return ROOF_TREE;
        if (type != Type.BIRCH && rand.nextInt(5) != 0) return rand.nextInt(10) == 0 ? BIG_TREE_FEATURE : TREE_FEATURE;
        return BIRCH_TREE;
    }

    /** The flower forest has one flower to a place, by the noise. */
    @Override
    public BlockFlower.EnumFlowerType pickRandomFlower(Random rand, BlockPos pos) {
        if (type != Type.FLOWER) return super.pickRandomFlower(rand, pos);
        double at = MathHelper.clamp((1.0D + GRASS_COLOR_NOISE.getValue(pos.getX() / 48.0D, pos.getZ() / 48.0D)) / 2.0D, 0.0D, 0.9999D);
        BlockFlower.EnumFlowerType[] all = BlockFlower.EnumFlowerType.values();
        BlockFlower.EnumFlowerType flower = all[(int) (at * all.length)];
        return flower == BlockFlower.EnumFlowerType.BLUE_ORCHID ? BlockFlower.EnumFlowerType.POPPY : flower;
    }

    @Override
    public void decorate(World worldIn, Random rand, BlockPos pos) {
        if (type == Type.ROOFED) addMushrooms(worldIn, rand, pos);
        if (TerrainGen.decorate(worldIn, rand, new ChunkPos(pos), Decorate.EventType.FLOWERS)) {
            int count = rand.nextInt(5) - 3;
            addDoublePlants(worldIn, rand, pos, type == Type.FLOWER ? count + 2 : count);
        }
        super.decorate(worldIn, rand, pos);
    }

    /** The roof of the roofed forest: a tree in each of the chunk's sixteen squares, one time in twenty a big mushroom. */
    public void addMushrooms(World worldIn, Random rand, BlockPos pos) {
        ChunkPos chunk = new ChunkPos(pos);
        for (int i = 0; i < 4; ++i) {
            for (int j = 0; j < 4; ++j) {
                int x = i * 4 + 1 + 8 + rand.nextInt(3);
                int z = j * 4 + 1 + 8 + rand.nextInt(3);
                BlockPos at = worldIn.getHeight(pos.add(x, 0, z));
                if (rand.nextInt(20) == 0 && TerrainGen.decorate(worldIn, rand, chunk, at, Decorate.EventType.BIG_SHROOM)) {
                    new WorldGenBigMushroom().generate(worldIn, rand, at);
                } else if (TerrainGen.decorate(worldIn, rand, chunk, at, Decorate.EventType.TREE)) {
                    WorldGenAbstractTree tree = getRandomTreeFeature(rand);
                    tree.setDecorationDefaults();
                    if (tree.generate(worldIn, rand, at)) tree.generateSaplings(worldIn, rand, at);
                }
            }
        }
    }

    @Override
    public Class<? extends Biome> getBiomeClass() {
        return BiomeForest.class;
    }

    /** The dark grass of the roofed forest. */
    static int mcc$roofed(int color) {
        return (color & 16711422) + 2634762 >> 1;
    }

    @Override
    public int getGrassColorAtPos(BlockPos pos) {
        int color = super.getGrassColorAtPos(pos);
        return this.type == Type.ROOFED ? mcc$roofed(color) : color;
    }

    @Override
    public String mcc$grassModifier(boolean own) {
        return this.type == Type.ROOFED && !own ? "dark_forest" : null;
    }

    public enum Type {
        NORMAL, FLOWER, BIRCH, ROOFED
    }

}
