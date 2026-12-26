package legacyconnector.v1_12_2.net.minecraft.world.gen.structure;

import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/**
 * 1.12.2 generator of nether fortresses, for the dimensions whose terrain a mod's chunk generator makes and for a mod's own generator that extends it. In a Nether
 * the modern game generates they are the modern game's: there this one starts none, and {@code getNearestStructurePos} and
 * {@code isInsideStructure} answer from the modern structures (see {@code Structures1122}).
 */
public class MapGenNetherBridge extends MapGenStructure {
    private final java.util.List<legacyconnector.v1_12_2.net.minecraft.world.biome.Biome.SpawnListEntry> spawnList = new java.util.ArrayList<>(java.util.List.of(
            new legacyconnector.v1_12_2.net.minecraft.world.biome.Biome.SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityBlaze.class, 10, 2, 3),
            new legacyconnector.v1_12_2.net.minecraft.world.biome.Biome.SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityPigZombie.class, 5, 4, 4),
            new legacyconnector.v1_12_2.net.minecraft.world.biome.Biome.SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityWitherSkeleton.class, 8, 5, 5),
            new legacyconnector.v1_12_2.net.minecraft.world.biome.Biome.SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.monster.EntitySkeleton.class, 2, 5, 5),
            new legacyconnector.v1_12_2.net.minecraft.world.biome.Biome.SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityMagmaCube.class, 3, 4, 4)));

    public MapGenNetherBridge() {
    }

    /** The mobs that spawn in fortresses (1.12's list; the modern fortress spawns its own). */
    public java.util.List<legacyconnector.v1_12_2.net.minecraft.world.biome.Biome.SpawnListEntry> getSpawnList() {
        return spawnList;
    }

    public MapGenNetherBridge(java.util.Map<String, String> options) {
    }

    @Override
    public String getStructureName() {
        return "Fortress";
    }

    @Override
    protected boolean canSpawnStructureAtCoords(int chunkX, int chunkZ) {
        if (mcc$gamesOwn(MapGenNetherBridge.class, -1)) return false;
        int fieldX = chunkX >> 4;
        int fieldZ = chunkZ >> 4;
        this.rand.setSeed((long) (fieldX ^ fieldZ << 4) ^ this.world.getSeed());
        this.rand.nextInt();
        if (this.rand.nextInt(3) != 0) return false;
        if (chunkX != (fieldX << 4) + 4 + this.rand.nextInt(8)) return false;
        return chunkZ == (fieldZ << 4) + 4 + this.rand.nextInt(8);
    }

    @Override
    protected StructureStart getStructureStart(int chunkX, int chunkZ) {
        if (mcc$gamesOwn(MapGenNetherBridge.class, -1)) return StructureStart.mcc$empty(chunkX, chunkZ);
        return new Start(this.world, this.rand, chunkX, chunkZ);
    }

    @Override
    public BlockPos getNearestStructurePos(World worldIn, BlockPos pos, boolean findUnexplored) {
        this.world = worldIn;
        if (mcc$gamesOwn(MapGenNetherBridge.class, -1)) return org.kylebeep.legacyconnector.v1_12_2.bridge.Structures1122.nearest(worldIn, "Fortress", pos, findUnexplored);
        return mcc$search(worldIn, pos, findUnexplored, false);
    }

    @Override
    public boolean isInsideStructure(BlockPos pos) {
        if (mcc$gamesOwn(MapGenNetherBridge.class, -1)) return org.kylebeep.legacyconnector.v1_12_2.bridge.Structures1122.inside(this.world, "Fortress", pos);
        return super.isInsideStructure(pos);
    }

    /** One fortress, from its first crossing on. */
    public static class Start extends StructureStart {
        public Start() {
        }

        public Start(World worldIn, java.util.Random random, int chunkX, int chunkZ) {
            super(chunkX, chunkZ);
            StructureNetherBridgePieces.Start first = new StructureNetherBridgePieces.Start(random, (chunkX << 4) + 2, (chunkZ << 4) + 2);
            this.components.add(first);
            first.buildComponent(first, this.components, random);
            java.util.List<StructureComponent> open = first.pendingChildren;
            while (!open.isEmpty()) open.remove(random.nextInt(open.size())).buildComponent(first, this.components, random);
            this.updateBoundingBox();
            this.setRandomHeight(worldIn, random, 48, 70);
        }
    }
}
