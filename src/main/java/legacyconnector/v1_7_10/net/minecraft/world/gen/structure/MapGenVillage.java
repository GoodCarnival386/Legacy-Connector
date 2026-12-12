package legacyconnector.v1_7_10.net.minecraft.world.gen.structure;

import java.util.Map;
import java.util.Random;

/** The village generator. Modern villages come from the overworld's own structure set, so this places none. */
public class MapGenVillage extends MapGenStructure {
    public static java.util.List<legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase> villageSpawnBiomes = new java.util.ArrayList<>();
    private int terrainType;

    public MapGenVillage() {
    }

    public MapGenVillage(Map options) {
    }

    /** 1.2.5 and 1.3: {@code new MapGenVillage(terrainType)} (0 normal, 1 superflat villages). */
    public MapGenVillage(int terrainType) {
        this.terrainType = terrainType;
    }

    private int field_82665_g = 32;
    private int field_82666_h = 8;

    @Override
    public String getStructureName() {
        return "Village";
    }

    /** One village per 32 by 32 chunks, where the biomes allow it (1.7.10's own rule; mods' generators override it). */
    @Override
    protected boolean canSpawnStructureAtCoords(int x, int z) {
        int cx = x, cz = z;
        if (x < 0) x -= this.field_82665_g - 1;
        if (z < 0) z -= this.field_82665_g - 1;
        int gx = x / this.field_82665_g;
        int gz = z / this.field_82665_g;
        Random random = this.worldObj.setRandomSeed(gx, gz, 10387312);
        gx *= this.field_82665_g;
        gz *= this.field_82665_g;
        gx += random.nextInt(this.field_82665_g - this.field_82666_h);
        gz += random.nextInt(this.field_82665_g - this.field_82666_h);
        return cx == gx && cz == gz && this.worldObj.getWorldChunkManager().areBiomesViable(cx * 16 + 8, cz * 16 + 8, 0, villageSpawnBiomes);
    }

    @Override
    protected StructureStart getStructureStart(int x, int z) {
        return new Start(this.worldObj, this.rand, x, z, this.terrainType);
    }

    /** A village: the well, its streets and the buildings along them, laid out as 1.7.10 did. */
    public static class Start extends StructureStart {
        private boolean hasMoreThanTwoComponents;

        public Start() {
        }

        public Start(legacyconnector.v1_7_10.net.minecraft.world.World world, Random rand, int chunkX, int chunkZ, int terrainType) {
            super(chunkX, chunkZ);
            java.util.List pieces = StructureVillagePieces.getStructureVillageWeightedPieceList(rand, terrainType);
            StructureVillagePieces.Start start = new StructureVillagePieces.Start(world.getWorldChunkManager(), 0, rand, (chunkX << 4) + 2, (chunkZ << 4) + 2, pieces, terrainType);
            try {
                start.biome = world.getBiomeGenForCoords((chunkX << 4) + 2, (chunkZ << 4) + 2);
            } catch (RuntimeException | LinkageError e) {
                // no biome: the vanilla look
            }
            this.components.add(start);
            start.buildComponent(start, this.components, rand);
            java.util.List paths = start.field_74930_j;
            java.util.List houses = start.field_74932_i;
            for (int guard = 0; (!paths.isEmpty() || !houses.isEmpty()) && guard < 512; guard++) {
                StructureComponent next;
                if (paths.isEmpty()) next = (StructureComponent) houses.remove(rand.nextInt(houses.size()));
                else next = (StructureComponent) paths.remove(rand.nextInt(paths.size()));
                next.buildComponent(start, this.components, rand);
            }
            this.updateBoundingBox();
            int n = 0;
            for (Object o : this.components) if (!(o instanceof StructureVillagePieces.Road)) n++;
            this.hasMoreThanTwoComponents = n > 2;
        }

        @Override
        public boolean isSizeableStructure() {
            return this.hasMoreThanTwoComponents;
        }
    }
}
