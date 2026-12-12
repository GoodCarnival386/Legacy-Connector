package legacyconnector.v1_7_10.net.minecraft.world.gen.structure;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;

/**
 * The village generator. The overworld's villages are the modern game's, so there this places none. In a mod's own dimension the terrain comes
 * from the mod's chunk provider, which brings its villages itself through this class (or a subclass with its own rule for where they go): they
 * are laid out here, with 1.7.10's spacing and the buildings of the modern village (see {@link StructureVillagePieces}).
 */
public class MapGenVillage extends MapGenStructure {
    public static List<BiomeGenBase> villageSpawnBiomes = new ArrayList<>(List.of(BiomeGenBase.plains, BiomeGenBase.desert, BiomeGenBase.savanna));
    private int terrainType;
    private int field_82665_g = 32;
    private int field_82666_h = 8;

    public MapGenVillage() {
    }

    /** {@code size} (of the villages) and {@code distance} (between them, in chunks), as the superflat settings give them. */
    public MapGenVillage(Map options) {
        if (options == null) return;
        this.terrainType = Math.max(0, number(options.get("size"), this.terrainType));
        this.field_82665_g = Math.max(this.field_82666_h + 1, number(options.get("distance"), this.field_82665_g));
    }

    private static int number(Object value, int fallback) {
        try {
            return value == null ? fallback : Integer.parseInt(value.toString().trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /** 1.2.5 and 1.3: {@code new MapGenVillage(terrainType)} (0 normal, 1 superflat villages). */
    public MapGenVillage(int terrainType) {
        this.terrainType = terrainType;
    }

    @Override
    public String getStructureName() {
        return "Village";
    }

    @Override
    protected boolean canSpawnStructureAtCoords(int x, int z) {
        var provider = this.worldObj == null ? null : World.mcc$get$provider(this.worldObj);
        if (provider == null || provider.dimensionId == 0) return false; // modern villages
        int cellX = Math.floorDiv(x, this.field_82665_g), cellZ = Math.floorDiv(z, this.field_82665_g);
        Random random = this.worldObj.setRandomSeed(cellX, cellZ, 10387312);
        int spread = this.field_82665_g - this.field_82666_h;
        int atX = cellX * this.field_82665_g + random.nextInt(spread), atZ = cellZ * this.field_82665_g + random.nextInt(spread);
        return x == atX && z == atZ && this.worldObj.getWorldChunkManager().areBiomesViable(x * 16 + 8, z * 16 + 8, 0, villageSpawnBiomes);
    }

    @Override
    protected StructureStart getStructureStart(int x, int z) {
        return new Start(this.worldObj, this.rand, x, z, this.terrainType);
    }

    /**
     * A village: its well, the roads from it, and the buildings along them. Made without a world it stands for a modern village (its start chunk)
     * where legacy code asks about the village it builds in (per-village building chances), and holds no pieces.
     */
    public static class Start extends StructureStart {
        /** More pieces than any village has; the layout ends by itself when no plot is free. */
        private static final int MAX_PIECES = 1024;

        private boolean hasMoreThanTwoComponents = true;

        public Start() {
        }

        public Start(World world, Random rand, int chunkX, int chunkZ, int size) {
            super(chunkX, chunkZ);
            if (world == null || world.getWorldChunkManager() == null) return;
            mcc$layout(world.getWorldChunkManager(), rand, chunkX, chunkZ, size, this.components);
            this.updateBoundingBox();
            int buildings = 0;
            for (Object piece : this.components) if (!(piece instanceof StructureVillagePieces.Road)) buildings++;
            this.hasMoreThanTwoComponents = buildings > 2; // the well is one of them
        }

        /** Lays a village out into {@code pieces}. */
        static void mcc$layout(legacyconnector.v1_7_10.net.minecraft.world.biome.WorldChunkManager manager, Random rand, int chunkX, int chunkZ, int size,
                List pieces) {
            StructureVillagePieces.Start start = new StructureVillagePieces.Start(manager, 0, rand, (chunkX << 4) + 2, (chunkZ << 4) + 2,
                    StructureVillagePieces.mcc$villageWeights(rand, size), size);
            pieces.add(start);
            start.buildComponent(start, pieces, rand);
            List roads = start.field_74930_j, houses = start.field_74932_i;
            while ((!roads.isEmpty() || !houses.isEmpty()) && pieces.size() < MAX_PIECES) {
                // every road first: the houses of one are only as close to the next as it leaves room for
                List open = roads.isEmpty() ? houses : roads;
                ((StructureComponent) open.remove(rand.nextInt(open.size()))).buildComponent(start, pieces, rand);
            }
        }

        @Override
        public boolean isSizeableStructure() {
            return hasMoreThanTwoComponents;
        }
    }
}
