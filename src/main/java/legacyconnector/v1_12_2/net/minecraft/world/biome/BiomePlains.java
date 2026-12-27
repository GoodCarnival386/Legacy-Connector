package legacyconnector.v1_12_2.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.BlockDoublePlant;
import legacyconnector.v1_12_2.net.minecraft.block.BlockFlower;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.ChunkPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenAbstractTree;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.DecorateBiomeEvent.Decorate;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.TerrainGen;

/** 1.12.2 plains: open grassland (no trees, many flowers and grass; sunflower plains add sunflower patches), horses and donkeys. */
public class BiomePlains extends Biome {
    protected boolean sunflowers;

    /** 1.8's {@code BiomeGenPlains(int id)}. */
    public BiomePlains(int id) {
        this(false, new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomePlains(boolean sunflowersIn, BiomeProperties properties) {
        super(properties);
        this.sunflowers = sunflowersIn;
        this.spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityHorse.class, 5, 2, 6));
        this.spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityDonkey.class, 1, 1, 3));
        this.decorator.treesPerChunk = 0;
        this.decorator.extraTreeChance = 0.05F;
        this.decorator.flowersPerChunk = 4;
        this.decorator.grassPerChunk = 10;
    }

    @Override
    public void addDefaultFlowers() {
        addFlower(mcc$flower(net.minecraft.world.level.block.Blocks.ORANGE_TULIP), 3);
        addFlower(mcc$flower(net.minecraft.world.level.block.Blocks.RED_TULIP), 3);
        addFlower(mcc$flower(net.minecraft.world.level.block.Blocks.PINK_TULIP), 3);
        addFlower(mcc$flower(net.minecraft.world.level.block.Blocks.WHITE_TULIP), 3);
        addFlower(mcc$flower(net.minecraft.world.level.block.Blocks.POPPY), 20);
        addFlower(mcc$flower(net.minecraft.world.level.block.Blocks.AZURE_BLUET), 20);
        addFlower(mcc$flower(net.minecraft.world.level.block.Blocks.OXEYE_DAISY), 20);
        addFlower(mcc$flower(net.minecraft.world.level.block.Blocks.DANDELION), 30);
    }

    /** Tulips in some places, else a dandelion or, two times in three, one of three others. */
    @Override
    public BlockFlower.EnumFlowerType pickRandomFlower(Random rand, BlockPos pos) {
        if (GRASS_COLOR_NOISE.getValue(pos.getX() / 200.0D, pos.getZ() / 200.0D) < -0.8D) {
            return switch (rand.nextInt(4)) {
                case 0 -> BlockFlower.EnumFlowerType.ORANGE_TULIP;
                case 1 -> BlockFlower.EnumFlowerType.RED_TULIP;
                case 2 -> BlockFlower.EnumFlowerType.PINK_TULIP;
                default -> BlockFlower.EnumFlowerType.WHITE_TULIP;
            };
        }
        if (rand.nextInt(3) <= 0) return BlockFlower.EnumFlowerType.DANDELION;
        int kind = rand.nextInt(3);
        return kind == 0 ? BlockFlower.EnumFlowerType.POPPY : kind == 1 ? BlockFlower.EnumFlowerType.HOUSTONIA : BlockFlower.EnumFlowerType.OXEYE_DAISY;
    }

    @Override
    public WorldGenAbstractTree getRandomTreeFeature(Random rand) {
        return rand.nextInt(3) == 0 ? BIG_TREE_FEATURE : TREE_FEATURE;
    }

    /** Whether a chunk with this corner is one of the tulip patches, which have no tall grass. */
    public static boolean mcc$tulips(BlockPos corner) {
        return GRASS_COLOR_NOISE.getValue((corner.getX() + 8) / 200.0D, (corner.getZ() + 8) / 200.0D) < -0.8D;
    }

    /** Many flowers where the tulips grow, elsewhere much grass and tall grass; sunflowers in their own plains. */
    @Override
    public void decorate(World worldIn, Random rand, BlockPos pos) {
        boolean tulips = mcc$tulips(pos);
        this.decorator.flowersPerChunk = tulips ? 15 : 4;
        this.decorator.grassPerChunk = tulips ? 5 : 10;
        if (!tulips) {
            DOUBLE_PLANT_GENERATOR.setPlantType(BlockDoublePlant.EnumPlantType.GRASS);
            if (TerrainGen.decorate(worldIn, rand, new ChunkPos(pos), Decorate.EventType.GRASS)) mcc$doublePlants(worldIn, rand, pos, 7);
        }
        if (sunflowers && TerrainGen.decorate(worldIn, rand, new ChunkPos(pos), Decorate.EventType.FLOWERS)) {
            DOUBLE_PLANT_GENERATOR.setPlantType(BlockDoublePlant.EnumPlantType.SUNFLOWER);
            mcc$doublePlants(worldIn, rand, pos, 10);
        }
        super.decorate(worldIn, rand, pos);
    }
}
