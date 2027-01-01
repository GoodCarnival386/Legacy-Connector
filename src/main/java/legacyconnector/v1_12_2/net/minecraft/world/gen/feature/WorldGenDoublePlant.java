package legacyconnector.v1_12_2.net.minecraft.world.gen.feature;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/**
 * 1.12.2's tall plants. Without a plant type the modern game's sunflower patch (its successor) is placed; with one
 * ({@code setPlantType(BlockDoublePlant.EnumPlantType)}, answered by {@code WorldSynth1122}) 64 tries scatter that plant as 1.12 did.
 */
public class WorldGenDoublePlant extends WorldGenerator {
    private net.minecraft.world.level.block.Block mcc$plant;

    public WorldGenDoublePlant() {
        super(false);
    }

    /** Selects the plant that {@link #generate} scatters (1.12 signature of {@link #mcc$setPlantType}). */
    public void setPlantType(legacyconnector.v1_12_2.net.minecraft.block.BlockDoublePlant.EnumPlantType plantType) {
        mcc$setPlantType(plantType == null ? null : plantType.name());
    }

    /** The legacy plant type by its constant name (SUNFLOWER, SYRINGA, GRASS, FERN, ROSE, PAEONIA). */
    public void mcc$setPlantType(String name) {
        this.mcc$plant = name == null ? null : switch (name) {
            case "SUNFLOWER" -> net.minecraft.world.level.block.Blocks.SUNFLOWER;
            case "SYRINGA" -> net.minecraft.world.level.block.Blocks.LILAC;
            case "GRASS" -> net.minecraft.world.level.block.Blocks.TALL_GRASS;
            case "FERN" -> net.minecraft.world.level.block.Blocks.LARGE_FERN;
            case "ROSE" -> net.minecraft.world.level.block.Blocks.ROSE_BUSH;
            case "PAEONIA" -> net.minecraft.world.level.block.Blocks.PEONY;
            default -> null;
        };
    }

    /** Air where the old block may be placed; the top of the world counts in the Nether alone. */
    private static boolean mcc$takes(World world, BlockPos pos) {
        return world.isAirBlock(pos) && (pos.getY() < 254 || !World.mcc$get$provider(world).isNether())
                && legacyconnector.v1_12_2.net.minecraft.init.Blocks.DOUBLE_PLANT.canPlaceBlockAt(world, pos);
    }

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position) {
        if (mcc$plant == null) {
            return org.kylebeep.legacyconnector.v1_12_2.bridge.ModernFeatures1122.place(worldIn, net.minecraft.data.worldgen.features.VegetationFeatures.PATCH_SUNFLOWER, rand, position);
        }
        Boolean answered = org.kylebeep.legacyconnector.api.internal.GeneratorAnswers.ask1122(org.kylebeep.legacyconnector.api.LegacyGenerators.Kind.DOUBLE_PLANTS, this, worldIn, rand, position, null, mcc$plant, 0, pos -> mcc$takes(worldIn, pos));
        if (answered != null) return answered;
        var access = worldIn == null ? null : worldIn.mcc$access();
        if (access == null || position == null) return false;
        boolean placed = false;
        var state = mcc$plant.defaultBlockState();
        for (int i = 0; i < 64; ++i) {
            BlockPos p = position.add(rand.nextInt(8) - rand.nextInt(8), rand.nextInt(4) - rand.nextInt(4), rand.nextInt(8) - rand.nextInt(8));
            if (!mcc$takes(worldIn, p)) continue;
            worldIn.mcc$setModernState(p, state, 2);
            worldIn.mcc$setModernState(p.up(), state.setValue(net.minecraft.world.level.block.DoublePlantBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 2);
            placed = true;
        }
        return placed;
    }
}
