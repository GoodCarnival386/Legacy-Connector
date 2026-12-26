package legacyconnector.v1_7_10.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** The jungle (and its edge): warm and wet, mods extend it for their own rainforests. */
public class BiomeGenJungle extends BiomeGenBase {
    private final boolean field_150614_aC;

    /** 1.6.4 and older. */
    public BiomeGenJungle(int id) {
        this(id, false);
    }

    public BiomeGenJungle(int id, boolean edge) {
        super(id);
        this.field_150614_aC = edge;
        this.theBiomeDecorator.grassPerChunk = 25;
        this.theBiomeDecorator.flowersPerChunk = 4;
        if (!edge) this.theBiomeDecorator.treesPerChunk = 50;
        else this.theBiomeDecorator.treesPerChunk = 2;
        if (!edge) this.spawnableMonsterList.add(new SpawnListEntry(legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityOcelot.class, 2, 1, 1));
        this.spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityChicken.class, 10, 4, 4));
    }

    /** Jungle trees and shrubs; the edge has no giant ones. */
    @Override
    public legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenAbstractTree func_150567_a(java.util.Random rand) {
        return org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaTrees1710.jungle(field_150614_aC, rand, worldGeneratorBigTree);
    }

    /** One patch in four is ferns. */
    @Override
    public legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenerator getRandomWorldGenForGrass(Random rand) {
        return new legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenTallGrass(legacyconnector.v1_7_10.net.minecraft.init.Blocks.tallgrass, rand.nextInt(4) == 0 ? 2 : 1);
    }

    /** Melons and vines. */
    @Override
    public void decorate(World world, Random rand, int chunkX, int chunkZ) {
        boolean here = mcc$own(world); // before the decorator, whose pass ends the modern biome's turn
        super.decorate(world, rand, chunkX, chunkZ);
        if (!here) return;
        int x = chunkX + rand.nextInt(16) + 8, z = chunkZ + rand.nextInt(16) + 8;
        int y = rand.nextInt(Math.max(1, world.getHeightValue(x, z) * 2));
        new legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenMelon().generate(world, rand, x, y, z);
        var vines = new legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenVines();
        for (int i = 0; i < 50; i++) vines.generate(world, rand, chunkX + rand.nextInt(16) + 8, 128, chunkZ + rand.nextInt(16) + 8);
    }
}
