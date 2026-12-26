package legacyconnector.v1_12_2.net.minecraft.world.gen.structure;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.ChunkPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraftforge.common.BiomeManager;

/**
 * 1.12.2 generator of strongholds, for the dimensions whose terrain a mod's chunk generator makes and for a mod's own generator that extends it. In an overworld
 * the modern game generates they are the modern game's: there this one starts none, and {@code getNearestStructurePos} and
 * {@code isInsideStructure} answer from the modern structures (see {@code Structures1122}).
 */
public class MapGenStronghold extends MapGenStructure {
    private boolean ranBiomeCheck;
    private ChunkPos[] structureCoords = new ChunkPos[128];
    private double distance = 32.0D;
    private int spread = 3;
    /** The biomes a stronghold is moved to when one is near: land of every kind but what mods took out, and those mods named. */
    public final List<Biome> allowedBiomes = new ArrayList<>();

    public MapGenStronghold() {
        for (Biome biome : Biome.REGISTRY) {
            if (biome != null && biome.getBaseHeight() > 0.0F && !BiomeManager.strongHoldBiomesBlackList.contains(biome)) this.allowedBiomes.add(biome);
        }
        for (Biome biome : BiomeManager.strongHoldBiomes) if (!this.allowedBiomes.contains(biome)) this.allowedBiomes.add(biome);
    }

    /** {@code distance}, {@code count} and {@code spread}, as the superflat settings give them. */
    public MapGenStronghold(java.util.Map<String, String> options) {
        this();
        if (options == null) return;
        if (options.get("distance") != null) this.distance = MathHelper.getDouble(options.get("distance"), this.distance, 1.0D);
        if (options.get("count") != null) this.structureCoords = new ChunkPos[MathHelper.getInt(options.get("count"), this.structureCoords.length, 1)];
        if (options.get("spread") != null) this.spread = MathHelper.getInt(options.get("spread"), this.spread, 1);
    }

    /** The places of all strongholds: those of the starts the save knows, the rest in rings around the middle of the world. */
    private synchronized void generatePositions() {
        if (this.ranBiomeCheck) return;
        this.initializeStructureData(this.world);
        int known = 0;
        for (StructureStart start : new ArrayList<>(this.structureMap.values())) {
            if (known < this.structureCoords.length) this.structureCoords[known++] = new ChunkPos(start.getChunkPosX(), start.getChunkPosZ());
        }
        Random random = new Random();
        random.setSeed(this.world.getSeed());
        double angle = random.nextDouble() * Math.PI * 2.0D;
        int ring = 0;
        int inRing = 0;
        int around = this.spread;
        if (known < this.structureCoords.length) {
            for (int i = 0; i < this.structureCoords.length; ++i) {
                double away = 4.0D * this.distance + this.distance * ring * 6.0D + (random.nextDouble() - 0.5D) * this.distance * 2.5D;
                int x = (int) Math.round(Math.cos(angle) * away);
                int z = (int) Math.round(Math.sin(angle) * away);
                BlockPos found = this.world.getBiomeProvider().findBiomePosition((x << 4) + 8, (z << 4) + 8, 112, this.allowedBiomes, random);
                if (found != null) {
                    x = found.getX() >> 4;
                    z = found.getZ() >> 4;
                }
                if (i >= known) this.structureCoords[i] = new ChunkPos(x, z);
                angle += Math.PI * 2.0D / around;
                if (++inRing == around) {
                    ++ring;
                    inRing = 0;
                    around += 2 * around / (ring + 1);
                    around = Math.min(around, this.structureCoords.length - i);
                    angle += random.nextDouble() * Math.PI * 2.0D;
                }
            }
        }
        this.ranBiomeCheck = true;
    }

    @Override
    public String getStructureName() {
        return "Stronghold";
    }

    @Override
    protected boolean canSpawnStructureAtCoords(int chunkX, int chunkZ) {
        if (mcc$gamesOwn(MapGenStronghold.class, 0)) return false;
        this.generatePositions();
        for (ChunkPos at : this.structureCoords) if (chunkX == at.x && chunkZ == at.z) return true;
        return false;
    }

    @Override
    protected StructureStart getStructureStart(int chunkX, int chunkZ) {
        if (mcc$gamesOwn(MapGenStronghold.class, 0)) return StructureStart.mcc$empty(chunkX, chunkZ);
        return new Start(this.world, this.rand, chunkX, chunkZ);
    }

    @Override
    public BlockPos getNearestStructurePos(World worldIn, BlockPos pos, boolean findUnexplored) {
        this.world = worldIn;
        if (mcc$gamesOwn(MapGenStronghold.class, 0)) return org.kylebeep.legacyconnector.v1_12_2.bridge.Structures1122.nearest(worldIn, "Stronghold", pos, findUnexplored);
        return mcc$nearest(pos);
    }

    @Override
    public boolean isInsideStructure(BlockPos pos) {
        if (mcc$gamesOwn(MapGenStronghold.class, 0)) return org.kylebeep.legacyconnector.v1_12_2.bridge.Structures1122.inside(this.world, "Stronghold", pos);
        return super.isInsideStructure(pos);
    }

    private BlockPos mcc$nearest(BlockPos pos) {
        this.generatePositions();
        BlockPos nearest = null;
        double best = Double.MAX_VALUE;
        for (ChunkPos at : this.structureCoords) {
            BlockPos here = new BlockPos((at.x << 4) + 8, 32, (at.z << 4) + 8);
            double away = here.distanceSq(pos);
            if (nearest == null || away < best) {
                nearest = here;
                best = away;
            }
        }
        return nearest;
    }

    /** One stronghold, from its stairs on, below the sea. It always has its portal room ({@link StructureStrongholdPieces.Stairs2} sees to it). */
    public static class Start extends StructureStart {
        public Start() {
        }

        public Start(World worldIn, Random random, int chunkX, int chunkZ) {
            super(chunkX, chunkZ);
            StructureStrongholdPieces.prepareStructurePieces();
            StructureStrongholdPieces.Stairs2 stairs = new StructureStrongholdPieces.Stairs2(0, random, (chunkX << 4) + 2, (chunkZ << 4) + 2);
            this.components.add(stairs);
            stairs.buildComponent(stairs, this.components, random);
            List<StructureComponent> open = stairs.pendingChildren;
            while (!open.isEmpty()) open.remove(random.nextInt(open.size())).buildComponent(stairs, this.components, random);
            this.updateBoundingBox();
            this.markAvailableHeight(worldIn, random, 10);
        }
    }
}
