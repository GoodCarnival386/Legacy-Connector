package legacyconnector.v1_12_2.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenAbstractTree;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenerator;
import org.kylebeep.legacyconnector.v1_12_2.bridge.VanillaTrees1122;

/** The jungle (and its edge): dense and giant trees, vines and melons, parrots and ocelots. */
public class BiomeJungle extends Biome {
    private final boolean isEdge;

    /** 1.8's {@code BiomeGenJungle(int id, boolean edge)}. */
    public BiomeJungle(int id, boolean edge) {
        this(edge, new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeJungle(boolean isEdgeIn, BiomeProperties properties) {
        super(properties);
        this.isEdge = isEdgeIn;
        decorator.treesPerChunk = isEdgeIn ? 2 : 50;
        decorator.grassPerChunk = 25;
        decorator.flowersPerChunk = 4;
        if (!isEdgeIn) spawnableMonsterList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityOcelot.class, 2, 1, 1));
        spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityParrot.class, 40, 1, 2));
        spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityChicken.class, 10, 4, 4));
    }

    @Override
    public WorldGenAbstractTree getRandomTreeFeature(Random rand) {
        return VanillaTrees1122.jungle(isEdge, rand, BIG_TREE_FEATURE);
    }

    @Override
    public WorldGenerator getRandomWorldGenForGrass(Random rand) {
        return VanillaTrees1122.grass(rand.nextInt(4) == 0);
    }

    @Override
    public void decorate(World worldIn, Random rand, BlockPos pos) {
        super.decorate(worldIn, rand, pos);
        VanillaTrees1122.melonsAndVines(worldIn, rand, pos);
    }
}
