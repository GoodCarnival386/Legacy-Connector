package legacyconnector.vb1_7_3.net.minecraft.world.gen.feature;

/** Beta 1.7.3 {@code WorldGenLightStone2}: the same cluster as {@link GlowstoneClusterFeature}, in a class of its own. */
public class GlowstoneClusterRareFeature extends Feature {
    private final GlowstoneClusterFeature cluster = new GlowstoneClusterFeature();

    @Override
    public boolean generate(legacyconnector.vb1_7_3.net.minecraft.world.World world, java.util.Random random, int x, int y, int z) {
        return cluster.generate(world, random, x, y, z);
    }
}
