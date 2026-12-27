package oldmod;

import legacyconnector.v1_7_10.cpw.mods.fml.common.IWorldGenerator;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.chunk.IChunkProvider;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenMinable;

/** An old generator that builds something and places ore veins behind it. */
public class OldVeins implements IWorldGenerator {
    private static class Vein extends WorldGenMinable {
        Vein() {
            super((legacyconnector.v1_7_10.net.minecraft.block.Block) null, 8);
        }
    }

    public Runnable building = () -> { };
    public int behind;

    @Override
    public void generate(java.util.Random random, int chunkX, int chunkZ, World world, IChunkProvider generator, IChunkProvider provider) {
        building.run();
        behind++;
        if (chunkX == Integer.MIN_VALUE) new Vein().generate(world, random, 0, 0, 0);
    }
}
