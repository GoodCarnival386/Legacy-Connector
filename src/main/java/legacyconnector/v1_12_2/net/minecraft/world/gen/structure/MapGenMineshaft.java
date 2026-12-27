package legacyconnector.v1_12_2.net.minecraft.world.gen.structure;

import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/**
 * 1.12.2 generator of mineshafts, for the dimensions whose terrain a mod's chunk generator makes and for a mod's own generator that extends it. In an overworld
 * the modern game generates they are the modern game's: there this one starts none, and {@code getNearestStructurePos} and
 * {@code isInsideStructure} answer from the modern structures (see {@code Structures1122}).
 */
public class MapGenMineshaft extends MapGenStructure {
    /** The kind of mineshaft: the ordinary one (oak) or the badlands one (dark oak, rails). */
    public enum Type {
        NORMAL, MESA;

        public static Type byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : NORMAL;
        }
    }

    private Type mcc$type = Type.NORMAL;
    private double chance = 0.004D;

    public MapGenMineshaft() {
    }

    public Type getMineshaftType() {
        return mcc$type;
    }

    public void setMineshaftType(Type type) {
        mcc$type = type == null ? Type.NORMAL : type;
    }

    /** {@code chance}, as the superflat settings give it. */
    public MapGenMineshaft(java.util.Map<String, String> options) {
        if (options != null && options.get("chance") != null) this.chance = MathHelper.getDouble(options.get("chance"), this.chance);
    }

    @Override
    public String getStructureName() {
        return "Mineshaft";
    }

    @Override
    protected boolean canSpawnStructureAtCoords(int chunkX, int chunkZ) {
        if (mcc$gamesOwn(MapGenMineshaft.class, 0)) return false;
        return this.rand.nextDouble() < this.chance && this.rand.nextInt(80) < Math.max(Math.abs(chunkX), Math.abs(chunkZ));
    }

    @Override
    protected StructureStart getStructureStart(int chunkX, int chunkZ) {
        if (mcc$gamesOwn(MapGenMineshaft.class, 0)) return StructureStart.mcc$empty(chunkX, chunkZ);
        var biome = this.world.getBiome(new BlockPos((chunkX << 4) + 8, 64, (chunkZ << 4) + 8));
        Type type = biome instanceof legacyconnector.v1_12_2.net.minecraft.world.biome.BiomeMesa ? Type.MESA : mcc$type;
        return new StructureMineshaftStart(this.world, this.rand, chunkX, chunkZ, type);
    }

    @Override
    public BlockPos getNearestStructurePos(World worldIn, BlockPos pos, boolean findUnexplored) {
        this.world = worldIn;
        if (mcc$gamesOwn(MapGenMineshaft.class, 0)) return org.kylebeep.legacyconnector.v1_12_2.bridge.Structures1122.nearest(worldIn, "Mineshaft", pos, findUnexplored);
        return mcc$search(worldIn, pos, findUnexplored, true);
    }

    @Override
    public boolean isInsideStructure(BlockPos pos) {
        if (mcc$gamesOwn(MapGenMineshaft.class, 0)) return org.kylebeep.legacyconnector.v1_12_2.bridge.Structures1122.inside(this.world, "Mineshaft", pos);
        return super.isInsideStructure(pos);
    }
}
