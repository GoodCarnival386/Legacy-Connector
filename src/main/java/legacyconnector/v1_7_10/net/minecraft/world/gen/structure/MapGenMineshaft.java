package legacyconnector.v1_7_10.net.minecraft.world.gen.structure;

import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.util.MathHelper;

/**
 * The abandoned mineshaft generator: 1.7.10's mineshafts for the dimensions whose terrain a mod's chunk provider makes, and for a mod's own generator that
 * extends it. The overworld's mineshafts are the modern game's, so there this one places none.
 */
public class MapGenMineshaft extends MapGenStructure {
    private double field_82673_e = 0.004D;

    public MapGenMineshaft() {
    }

    /** {@code chance} (of a mineshaft in a chunk), as the superflat settings give it. */
    public MapGenMineshaft(Map options) {
        if (options != null && options.get("chance") instanceof String chance) this.field_82673_e = MathHelper.parseDoubleWithDefault(chance, this.field_82673_e);
    }

    @Override
    public String getStructureName() {
        return "Mineshaft";
    }

    /** Four in a thousand chunks, fewer near the middle of the world. */
    @Override
    protected boolean canSpawnStructureAtCoords(int x, int z) {
        if (mcc$gamesOwn(MapGenMineshaft.class, 0)) return false;
        return this.rand.nextDouble() < this.field_82673_e && this.rand.nextInt(80) < Math.max(Math.abs(x), Math.abs(z));
    }

    @Override
    protected StructureStart getStructureStart(int x, int z) {
        return mcc$gamesOwn(MapGenMineshaft.class, 0) ? null : new StructureMineshaftStart(this.worldObj, this.rand, x, z);
    }
}
