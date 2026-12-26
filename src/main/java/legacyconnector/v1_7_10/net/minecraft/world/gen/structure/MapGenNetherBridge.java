package legacyconnector.v1_7_10.net.minecraft.world.gen.structure;

/**
 * The nether fortress generator: 1.7.10's fortresses for the dimensions whose terrain a mod's chunk provider makes, and for a mod's own generator that
 * extends it. The Nether's fortresses are the modern game's, so there this one places none.
 */
public class MapGenNetherBridge extends MapGenStructure {
    public MapGenNetherBridge() {
        // 1.7.10 coremods added fortress mobs at the end of the constructor (instance initialisers, the list included, ran before)
        org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSitesWorld.fortressSpawns(this);
    }

    /** The mobs that spawn inside fortresses: blazes, zombie pigmen, skeletons and magma cubes. */
    private final java.util.List<legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase.SpawnListEntry> spawnList = new java.util.ArrayList<>();

    {
        mcc$spawn(spawnList, "Blaze", 10, 2, 3);
        mcc$spawn(spawnList, "PigZombie", 5, 4, 4);
        mcc$spawn(spawnList, "Skeleton", 10, 4, 4);
        mcc$spawn(spawnList, "LavaSlime", 3, 4, 4);
    }

    /** Adds a spawn entry for a vanilla mob by its 1.7.10 name (left out when its legacy class is not available). */
    static void mcc$spawn(java.util.List<legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase.SpawnListEntry> list, String name, int weight, int min, int max) {
        Class<?> cls = legacyconnector.v1_7_10.net.minecraft.entity.EntityList.stringToClassMapping.get(name);
        if (cls != null) list.add(new legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase.SpawnListEntry(cls, weight, min, max));
    }

    public java.util.List getSpawnList() {
        return spawnList;
    }

    @Override
    public String getStructureName() {
        return "Fortress";
    }

    @Override
    protected boolean canSpawnStructureAtCoords(int x, int z) {
        if (mcc$gamesOwn(MapGenNetherBridge.class, -1)) return false;
        int fieldX = x >> 4;
        int fieldZ = z >> 4;
        this.rand.setSeed((long) (fieldX ^ fieldZ << 4) ^ this.worldObj.getSeed());
        this.rand.nextInt();
        if (this.rand.nextInt(3) != 0) return false;
        return x == (fieldX << 4) + 4 + this.rand.nextInt(8) && z == (fieldZ << 4) + 4 + this.rand.nextInt(8);
    }

    @Override
    protected StructureStart getStructureStart(int x, int z) {
        return mcc$gamesOwn(MapGenNetherBridge.class, -1) ? null : new Start(this.worldObj, this.rand, x, z);
    }

    public static class Start extends StructureStart {
        public Start() {
        }

        public Start(legacyconnector.v1_7_10.net.minecraft.world.World world, java.util.Random rand, int chunkX, int chunkZ) {
            super(chunkX, chunkZ);
            StructureNetherBridgePieces.Start first = new StructureNetherBridgePieces.Start(rand, (chunkX << 4) + 2, (chunkZ << 4) + 2);
            this.components.add(first);
            first.buildComponent(first, this.components, rand);
            java.util.List open = first.field_74967_d;
            while (!open.isEmpty()) {
                ((StructureComponent) open.remove(rand.nextInt(open.size()))).buildComponent(first, this.components, rand);
            }
            this.updateBoundingBox();
            this.setRandomHeight(world, rand, 48, 70);
        }
    }
}
