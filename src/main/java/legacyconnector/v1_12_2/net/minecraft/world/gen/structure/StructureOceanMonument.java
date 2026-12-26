package legacyconnector.v1_12_2.net.minecraft.world.gen.structure;

import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/**
 * 1.12.2 generator of ocean monuments, for the dimensions whose terrain a mod's chunk generator makes and for a mod's own generator that extends it. In an overworld
 * the modern game generates they are the modern game's: there this one starts none, and {@code getNearestStructurePos} and
 * {@code isInsideStructure} answer from the modern structures (see {@code Structures1122}).
 */
public class StructureOceanMonument extends MapGenStructure {
    /** The biomes that must be all round a monument, and those its middle may be in. */
    public static final java.util.List<legacyconnector.v1_12_2.net.minecraft.world.biome.Biome> WATER_BIOMES = java.util.Arrays.asList(
            legacyconnector.v1_12_2.net.minecraft.init.Biomes.OCEAN, legacyconnector.v1_12_2.net.minecraft.init.Biomes.DEEP_OCEAN,
            legacyconnector.v1_12_2.net.minecraft.init.Biomes.RIVER, legacyconnector.v1_12_2.net.minecraft.init.Biomes.FROZEN_OCEAN,
            legacyconnector.v1_12_2.net.minecraft.init.Biomes.FROZEN_RIVER);
    public static final java.util.List<legacyconnector.v1_12_2.net.minecraft.world.biome.Biome> SPAWN_BIOMES = java.util.Arrays.asList(
            legacyconnector.v1_12_2.net.minecraft.init.Biomes.DEEP_OCEAN);

    private int spacing = 32;
    private int separation = 5;

    public StructureOceanMonument() {
    }

    /** {@code spacing} and {@code separation} (in chunks), as the superflat settings give them. */
    public StructureOceanMonument(java.util.Map<String, String> options) {
        if (options == null) return;
        if (options.get("spacing") != null) this.spacing = legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper.getInt(options.get("spacing"), this.spacing, 1);
        if (options.get("separation") != null) this.separation = legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper.getInt(options.get("separation"), this.separation, 1);
    }

    private final java.util.List<legacyconnector.v1_12_2.net.minecraft.world.biome.Biome.SpawnListEntry> monsters = new java.util.ArrayList<>(java.util.List.of(new legacyconnector.v1_12_2.net.minecraft.world.biome.Biome.SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityGuardian.class, 1, 2, 4)));

    /** The mobs that spawn in monuments (guardians). */
    public java.util.List<legacyconnector.v1_12_2.net.minecraft.world.biome.Biome.SpawnListEntry> getMonsters() {
        return monsters;
    }

    @Override
    public String getStructureName() {
        return "Monument";
    }

    @Override
    protected boolean canSpawnStructureAtCoords(int chunkX, int chunkZ) {
        if (mcc$gamesOwn(StructureOceanMonument.class, 0)) return false;
        int fieldX = mcc$field(chunkX, this.spacing);
        int fieldZ = mcc$field(chunkZ, this.spacing);
        java.util.Random random = this.world.setRandomSeed(fieldX, fieldZ, 10387313);
        int room = this.spacing - this.separation;
        int x = fieldX * this.spacing + (random.nextInt(room) + random.nextInt(room)) / 2;
        int z = fieldZ * this.spacing + (random.nextInt(room) + random.nextInt(room)) / 2;
        if (chunkX != x || chunkZ != z) return false;
        var biomes = this.world.getBiomeProvider();
        return biomes.areBiomesViable(chunkX * 16 + 8, chunkZ * 16 + 8, 16, SPAWN_BIOMES) && biomes.areBiomesViable(chunkX * 16 + 8, chunkZ * 16 + 8, 29, WATER_BIOMES);
    }

    @Override
    protected StructureStart getStructureStart(int chunkX, int chunkZ) {
        if (mcc$gamesOwn(StructureOceanMonument.class, 0)) return StructureStart.mcc$empty(chunkX, chunkZ);
        return new StartMonument(this.world, this.rand, chunkX, chunkZ);
    }

    @Override
    public BlockPos getNearestStructurePos(World worldIn, BlockPos pos, boolean findUnexplored) {
        this.world = worldIn;
        if (mcc$gamesOwn(StructureOceanMonument.class, 0)) return org.kylebeep.legacyconnector.v1_12_2.bridge.Structures1122.nearest(worldIn, "Monument", pos, findUnexplored);
        return findNearestStructurePosBySpacing(worldIn, this, pos, this.spacing, this.separation, 10387313, true, 100, findUnexplored);
    }

    @Override
    public boolean isInsideStructure(BlockPos pos) {
        if (mcc$gamesOwn(StructureOceanMonument.class, 0)) return org.kylebeep.legacyconnector.v1_12_2.bridge.Structures1122.inside(this.world, "Monument", pos);
        return super.isInsideStructure(pos);
    }

    @Override
    public boolean isPositionInStructure(World worldIn, BlockPos pos) {
        this.world = worldIn;
        if (mcc$gamesOwn(StructureOceanMonument.class, 0)) return org.kylebeep.legacyconnector.v1_12_2.bridge.Structures1122.inside(worldIn, "Monument", pos);
        return super.isPositionInStructure(worldIn, pos);
    }

    /** A monument a mod's generator starts in a chunk: one monument building centred on the chunk, facing a random way (1.12's seeding). */
    public static class StartMonument extends StructureStart {
        private final java.util.Set<legacyconnector.v1_12_2.net.minecraft.util.math.ChunkPos> processed = new java.util.HashSet<>();
        private boolean wasCreated;

        public StartMonument() {
        }

        public StartMonument(World worldIn, java.util.Random random, int chunkX, int chunkZ) {
            super(chunkX, chunkZ);
            this.create(worldIn, random, chunkX, chunkZ);
        }

        private void create(World worldIn, java.util.Random random, int chunkX, int chunkZ) {
            random.setSeed(worldIn.getSeed());
            long i = random.nextLong();
            long j = random.nextLong();
            long k = (long) chunkX * i;
            long l = (long) chunkZ * j;
            random.setSeed(k ^ l ^ worldIn.getSeed());
            int x = chunkX * 16 + 8 - 29;
            int z = chunkZ * 16 + 8 - 29;
            var facing = legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.Plane.HORIZONTAL.random(random);
            this.components.add(new StructureOceanMonumentPieces.MonumentBuilding(random, x, z, facing));
            this.updateBoundingBox();
            this.wasCreated = true;
        }

        @Override
        public void generateStructure(World worldIn, java.util.Random rand, StructureBoundingBox structurebb) {
            if (!this.wasCreated) {
                this.components.clear();
                this.create(worldIn, rand, this.getChunkPosX(), this.getChunkPosZ());
            }
            super.generateStructure(worldIn, rand, structurebb);
        }

        @Override
        public boolean isValidForPostProcess(legacyconnector.v1_12_2.net.minecraft.util.math.ChunkPos pair) {
            return !this.processed.contains(pair) && super.isValidForPostProcess(pair);
        }

        @Override
        public void notifyPostProcessAt(legacyconnector.v1_12_2.net.minecraft.util.math.ChunkPos pair) {
            super.notifyPostProcessAt(pair);
            this.processed.add(pair);
        }

        @Override
        public void writeToNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tagCompound) {
            super.writeToNBT(tagCompound);
            var list = new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagList();
            for (var pos : this.processed) {
                var tag = new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound();
                tag.setInteger("X", pos.x);
                tag.setInteger("Z", pos.z);
                list.appendTag(tag);
            }
            tagCompound.setTag("Processed", list);
        }

        @Override
        public void readFromNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tagCompound) {
            super.readFromNBT(tagCompound);
            this.wasCreated = true;
            if (tagCompound.hasKey("Processed", 9)) {
                var list = tagCompound.getTagList("Processed", 10);
                for (int i = 0; i < list.tagCount(); ++i) {
                    var tag = list.getCompoundTagAt(i);
                    this.processed.add(new legacyconnector.v1_12_2.net.minecraft.util.math.ChunkPos(tag.getInteger("X"), tag.getInteger("Z")));
                }
            }
        }
    }
}
