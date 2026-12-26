package legacyconnector.v1_12_2.net.minecraft.world.gen.structure;

import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/**
 * 1.12.2 generator of villages. The modern game places these structures itself, so this one starts none of its own; the queries
 * legacy code makes ({@code getNearestStructurePos}, {@code isInsideStructure}) answer from the modern structures (see
 * {@code Structures1122}).
 */
public class MapGenVillage extends MapGenStructure {
    /** The biomes villages may start in (plains, desert, savanna, taiga, and those mods add through {@code BiomeManager.addVillageBiome}). */
    public static java.util.List<legacyconnector.v1_12_2.net.minecraft.world.biome.Biome> VILLAGE_SPAWN_BIOMES =
            legacyconnector.v1_12_2.net.minecraftforge.common.BiomeManager.mcc$villageBiomes();

    /** Mods write these three by reflection or a mixin; the distances reach the modern villages (LegacyVillageGrid), the size does not. */
    private int size;
    private int distance;
    private int minTownSeparation;

    public MapGenVillage() {
        this.distance = 32;
        this.minTownSeparation = 8;
    }

    /** {@code size} (of the villages) and {@code distance} (between them, in chunks), as the superflat settings give them. */
    public MapGenVillage(java.util.Map<String, String> options) {
        this();
        if (options == null) return;
        this.size = number(options.get("size"), this.size, 0);
        this.distance = number(options.get("distance"), this.distance, this.minTownSeparation + 1);
    }

    private static int number(String value, int fallback, int least) {
        try {
            return value == null ? fallback : Math.max(least, Integer.parseInt(value.trim()));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /** Whether villages stand where the game's own rule puts them (no subclass with another one). */
    public final boolean mcc$gamesPlacement() {
        for (Class<?> c = getClass(); c != MapGenVillage.class; c = c.getSuperclass()) {
            for (var m : org.kylebeep.legacyconnector.util.Declared.methods(c)) if (m.getName().equals("canSpawnStructureAtCoords") || m.getName().equals("getStructureStart")) return false;
        }
        return true;
    }

    public final org.kylebeep.legacyconnector.core.worldgen.LegacyVillageGrid mcc$grid() {
        return org.kylebeep.legacyconnector.core.worldgen.LegacyVillageGrid.of(this.distance, this.minTownSeparation);
    }

    @Override
    public String getStructureName() {
        return "Village";
    }

    @Override
    protected boolean canSpawnStructureAtCoords(int chunkX, int chunkZ) {
        return false;
    }

    @Override
    protected StructureStart getStructureStart(int chunkX, int chunkZ) {
        return StructureStart.mcc$empty(chunkX, chunkZ);
    }

    @Override
    public BlockPos getNearestStructurePos(World worldIn, BlockPos pos, boolean findUnexplored) {
        this.world = worldIn;
        return org.kylebeep.legacyconnector.v1_12_2.bridge.Structures1122.nearest(worldIn, "Village", pos, findUnexplored);
    }

    @Override
    public boolean isInsideStructure(BlockPos pos) {
        return org.kylebeep.legacyconnector.v1_12_2.bridge.Structures1122.inside(this.world, "Village", pos) || super.isInsideStructure(pos);
    }
}
