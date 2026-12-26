package legacyconnector.v1_12_2.net.minecraft.world.gen.structure;

import legacyconnector.v1_12_2.net.minecraft.util.Rotation;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/**
 * 1.12.2 generator of woodland mansions, for the dimensions whose terrain a mod's chunk generator makes and for a mod's own generator that extends it. In an overworld
 * the modern game generates they are the modern game's: there this one starts none, and {@code getNearestStructurePos} and
 * {@code isInsideStructure} answer from the modern structures (see {@code Structures1122}).
 */
public class WoodlandMansion extends MapGenStructure {
    private legacyconnector.v1_12_2.net.minecraft.world.gen.ChunkGeneratorOverworld provider;

    public WoodlandMansion() {
    }

    public static final java.util.List<legacyconnector.v1_12_2.net.minecraft.world.biome.Biome> ALLOWED_BIOMES = java.util.Arrays.asList(
            legacyconnector.v1_12_2.net.minecraft.init.Biomes.ROOFED_FOREST, legacyconnector.v1_12_2.net.minecraft.init.Biomes.MUTATED_ROOFED_FOREST);

    /** The mansion generator of an overworld generator (1.12 used it for the terrain height at a candidate). */
    public WoodlandMansion(legacyconnector.v1_12_2.net.minecraft.world.gen.ChunkGeneratorOverworld chunkGenerator) {
        this.provider = chunkGenerator;
    }

    @Override
    public String getStructureName() {
        return "Mansion";
    }

    @Override
    protected boolean canSpawnStructureAtCoords(int chunkX, int chunkZ) {
        if (mcc$gamesOwn(WoodlandMansion.class, 0)) return false;
        int fieldX = mcc$field(chunkX, 80);
        int fieldZ = mcc$field(chunkZ, 80);
        java.util.Random random = this.world.setRandomSeed(fieldX, fieldZ, 10387319);
        int x = fieldX * 80 + (random.nextInt(60) + random.nextInt(60)) / 2;
        int z = fieldZ * 80 + (random.nextInt(60) + random.nextInt(60)) / 2;
        return chunkX == x && chunkZ == z && this.world.getBiomeProvider().areBiomesViable(chunkX * 16 + 8, chunkZ * 16 + 8, 32, ALLOWED_BIOMES);
    }

    @Override
    protected StructureStart getStructureStart(int chunkX, int chunkZ) {
        if (mcc$gamesOwn(WoodlandMansion.class, 0)) return StructureStart.mcc$empty(chunkX, chunkZ);
        return new Start(this.world, this.provider, this.rand, chunkX, chunkZ);
    }

    @Override
    public BlockPos getNearestStructurePos(World worldIn, BlockPos pos, boolean findUnexplored) {
        this.world = worldIn;
        if (mcc$gamesOwn(WoodlandMansion.class, 0)) return org.kylebeep.legacyconnector.v1_12_2.bridge.Structures1122.nearest(worldIn, "Mansion", pos, findUnexplored);
        return mcc$nearest(worldIn, pos, findUnexplored);
    }

    @Override
    public boolean isInsideStructure(BlockPos pos) {
        if (mcc$gamesOwn(WoodlandMansion.class, 0)) return org.kylebeep.legacyconnector.v1_12_2.bridge.Structures1122.inside(this.world, "Mansion", pos);
        return super.isInsideStructure(pos);
    }

    private BlockPos mcc$nearest(World worldIn, BlockPos pos, boolean findUnexplored) {
        var biomes = worldIn.getBiomeProvider();
        if (biomes.isFixedBiome() && biomes.getFixedBiome() != legacyconnector.v1_12_2.net.minecraft.init.Biomes.ROOFED_FOREST) return null;
        return findNearestStructurePosBySpacing(worldIn, this, pos, 80, 20, 10387319, true, 100, findUnexplored);
    }

    /** One mansion on the ground of its chunk; none where that is lower than 60. What is open under it is filled with cobblestone. */
    public static class Start extends StructureStart {
        /** Only those that stand are saved, so one that was read stands (1.12.2 forgot it and left a mansion half built after a restart). */
        private boolean isValid = true;

        public Start() {
        }

        public Start(World worldIn, legacyconnector.v1_12_2.net.minecraft.world.gen.ChunkGeneratorOverworld generator, java.util.Random random, int chunkX, int chunkZ) {
            super(chunkX, chunkZ);
            this.create(worldIn, generator, random, chunkX, chunkZ);
        }

        private void create(World worldIn, legacyconnector.v1_12_2.net.minecraft.world.gen.ChunkGeneratorOverworld generator, java.util.Random random, int chunkX, int chunkZ) {
            this.isValid = false;
            Rotation rotation = Rotation.values()[random.nextInt(Rotation.values().length)];
            if (generator == null) return;
            var primer = new legacyconnector.v1_12_2.net.minecraft.world.chunk.ChunkPrimer();
            generator.setBlocksInChunk(chunkX, chunkZ, primer);
            int dx = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.CLOCKWISE_180 ? -5 : 5;
            int dz = rotation == Rotation.CLOCKWISE_180 || rotation == Rotation.COUNTERCLOCKWISE_90 ? -5 : 5;
            int ground = Math.min(Math.min(primer.findGroundBlockIdx(7, 7), primer.findGroundBlockIdx(7, 7 + dz)),
                    Math.min(primer.findGroundBlockIdx(7 + dx, 7), primer.findGroundBlockIdx(7 + dx, 7 + dz)));
            if (ground < 60) return;
            java.util.List<StructureComponent> pieces = new java.util.LinkedList<>();
            WoodlandMansionPieces.generateMansion(null, new BlockPos(chunkX * 16 + 8, ground + 1, chunkZ * 16 + 8), rotation, pieces, random);
            this.components.addAll(pieces);
            this.updateBoundingBox();
            this.isValid = !pieces.isEmpty();
        }

        @Override
        public void generateStructure(World worldIn, java.util.Random rand, StructureBoundingBox box) {
            super.generateStructure(worldIn, rand, box);
            int floor = this.boundingBox.minY;
            for (int x = box.minX; x <= box.maxX; ++x) {
                for (int z = box.minZ; z <= box.maxZ; ++z) {
                    BlockPos pos = new BlockPos(x, floor, z);
                    if (worldIn.isAirBlock(pos) || !this.boundingBox.isVecInside(pos)) continue;
                    boolean inside = false;
                    for (StructureComponent piece : this.components) inside |= piece.getBoundingBox().isVecInside(pos);
                    if (!inside) continue;
                    for (int y = floor - 1; y > 1; --y) {
                        BlockPos below = new BlockPos(x, y, z);
                        if (!worldIn.isAirBlock(below) && !worldIn.getBlockState(below).getMaterial().isLiquid()) break;
                        worldIn.setBlockState(below, legacyconnector.v1_12_2.net.minecraft.init.Blocks.COBBLESTONE.getDefaultState(), 2);
                    }
                }
            }
        }

        @Override
        public boolean isSizeableStructure() {
            return this.isValid;
        }
    }

    @Override
    public boolean isPositionInStructure(World worldIn, BlockPos pos) {
        this.world = worldIn;
        if (mcc$gamesOwn(WoodlandMansion.class, 0)) return org.kylebeep.legacyconnector.v1_12_2.bridge.Structures1122.inside(worldIn, "Mansion", pos);
        return super.isPositionInStructure(worldIn, pos);
    }
}
