package legacyconnector.v1_12_2.net.minecraft.world.gen.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import legacyconnector.v1_12_2.net.minecraft.init.Biomes;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraft.world.biome.BiomeProvider;
import legacyconnector.v1_12_2.net.minecraft.world.biome.BiomeProviderSingle;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.VillagerRegistry;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.bridge.StatesBridge1122;

/** A 1.12.2 village where a mod's generator makes the land: its well, roads and houses are laid out and built as 1.12.2 did. */
class VillageLayout1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** Grass up to y 63 with one biome, kept in a map. */
    private static final class Land extends World {
        final Map<net.minecraft.core.BlockPos, BlockState> blocks;
        final Biome biome;

        Land(Biome biome) {
            this(biome, new HashMap<>());
        }

        private Land(Biome biome, Map<net.minecraft.core.BlockPos, BlockState> blocks) {
            super(access(blocks));
            this.blocks = blocks;
            this.biome = biome;
        }

        private static BlockState at(Map<net.minecraft.core.BlockPos, BlockState> blocks, net.minecraft.core.BlockPos p) {
            var set = blocks.get(p);
            return set != null ? set : (p.getY() > 63 ? Blocks.AIR : Blocks.GRASS_BLOCK).defaultBlockState();
        }

        private static LevelAccessor access(Map<net.minecraft.core.BlockPos, BlockState> blocks) {
            return (LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(), new Class<?>[] {LevelAccessor.class}, (proxy, method, args) -> switch (method.getName()) {
                case "getBlockState" -> at(blocks, (net.minecraft.core.BlockPos) args[0]);
                case "getFluidState" -> at(blocks, (net.minecraft.core.BlockPos) args[0]).getFluidState();
                case "setBlock" -> {
                    blocks.put(((net.minecraft.core.BlockPos) args[0]).immutable(), (BlockState) args[1]);
                    yield true;
                }
                case "getMinBuildHeight" -> -64;
                case "getMaxBuildHeight" -> 320;
                case "hasChunk", "isLoaded", "hasChunkAt" -> true;
                default -> method.isDefault() ? InvocationHandler.invokeDefault(proxy, method, args)
                        : method.getReturnType() == boolean.class ? (Object) false : method.getReturnType() == int.class ? (Object) 0 : null;
            });
        }

        @Override
        public BlockState mcc$state(net.minecraft.core.BlockPos p) {
            return at(blocks, p);
        }

        @Override
        public boolean mcc$setModernState(BlockPos pos, BlockState state, int flags) {
            blocks.put(new net.minecraft.core.BlockPos(pos.getX(), pos.getY(), pos.getZ()), state);
            return true;
        }

        @Override
        public BlockPos getTopSolidOrLiquidBlock(BlockPos pos) {
            return new BlockPos(pos.getX(), 64, pos.getZ());
        }

        @Override
        public BiomeProvider getBiomeProvider() {
            return new BiomeProviderSingle(biome);
        }

        @Override
        public long getSeed() {
            return 42L;
        }

        BlockState at(StructureComponent piece, int x, int y, int z) {
            return mcc$state(new net.minecraft.core.BlockPos(piece.getXWithOffset(x, z), piece.getYWithOffset(y), piece.getZWithOffset(x, z)));
        }

        Map<String, Integer> count() {
            Map<String, Integer> out = new TreeMap<>();
            for (var state : blocks.values()) out.merge(state.getBlock().toString(), 1, Integer::sum);
            return out;
        }
    }

    /** A mod's generator, so not the one whose villages the modern game places. */
    private static final class Own extends MapGenVillage {
        Own(World world) {
            this.world = world;
        }
    }

    private static final StructureBoundingBox EVERYWHERE = new StructureBoundingBox(-10000, 0, -10000, 10000, 255, 10000);

    private static StructureVillagePieces.Start well(Biome biome) {
        for (long seed = 1; ; ++seed) {
            Random random = new Random(seed);
            var start = new StructureVillagePieces.Start(new BiomeProviderSingle(biome), 0, random, 2, 2, StructureVillagePieces.getStructureVillageWeightedPieceList(random, 0), 0);
            if (!start.isZombieInfested) return start;
        }
    }

    private interface Kind {
        StructureVillagePieces.Village make(StructureVillagePieces.Start start, List<StructureComponent> list, Random random, int x, int y, int z, EnumFacing facing, int type);
    }

    private static final Map<String, Kind> KINDS = new TreeMap<>(Map.of(
            "House4Garden", StructureVillagePieces.House4Garden::createPiece, "Church", StructureVillagePieces.Church::createPiece,
            "House1", StructureVillagePieces.House1::createPiece, "WoodHut", StructureVillagePieces.WoodHut::createPiece,
            "Hall", StructureVillagePieces.Hall::createPiece, "Field1", StructureVillagePieces.Field1::createPiece,
            "Field2", StructureVillagePieces.Field2::createPiece, "House2", StructureVillagePieces.House2::createPiece,
            "House3", StructureVillagePieces.House3::createPiece));

    private static StructureVillagePieces.Village build(String kind, Land land, EnumFacing facing, boolean infested) {
        var start = well(land.biome);
        start.isZombieInfested = infested;
        var piece = KINDS.get(kind).make(start, new ArrayList<>(), new Random(5), 100, 64, 100, facing, 1);
        assertNotNull(piece, kind);
        assertTrue(piece.addComponentParts(land, new Random(9), EVERYWHERE));
        return piece;
    }

    @Test
    void oneVillageInEveryFieldOfTheSpacing() {
        var generator = new Own(new Land(Biomes.PLAINS));
        for (int fieldX = -1; fieldX <= 1; ++fieldX) {
            int found = 0;
            for (int x = 0; x < 32; ++x) {
                for (int z = 0; z < 32; ++z) {
                    if (!generator.canSpawnStructureAtCoords(fieldX * 32 + x, z)) continue;
                    ++found;
                    assertTrue(x < 24 && z < 24, x + " " + z);
                }
            }
            assertEquals(1, found);
        }
        var sea = new Own(new Land(Biomes.OCEAN));
        for (int x = 0; x < 32; ++x) for (int z = 0; z < 32; ++z) assertFalse(sea.canSpawnStructureAtCoords(x, z));
    }

    @Test
    void aVillageIsLaidOutAndBuilt() {
        int sizeable = 0;
        for (long seed = 0; seed < 12; ++seed) {
            var land = new Land(Biomes.PLAINS);
            var village = new MapGenVillage.Start(land, new Random(seed), 0, 0, 0);
            var again = new MapGenVillage.Start(land, new Random(seed), 0, 0, 0);
            assertEquals(boxes(village), boxes(again), "the same numbers make the same village");
            int roads = 0, houses = 0;
            for (var piece : village.getComponents()) {
                if (piece instanceof StructureVillagePieces.Road) ++roads;
                else ++houses;
                for (var other : village.getComponents()) {
                    if (piece != other) assertFalse(piece.getBoundingBox().intersectsWith(other.getBoundingBox()), piece.getBoundingBox() + " in " + other.getBoundingBox());
                }
            }
            assertTrue(roads >= 4, "a road leaves the well to every side: " + roads);
            assertEquals(houses > 2, village.isSizeableStructure());
            if (village.isSizeableStructure()) ++sizeable;
            village.generateStructure(land, new Random(seed), EVERYWHERE);
            assertTrue(land.count().getOrDefault(Blocks.WATER.toString(), 0) >= 40, "the well");
            assertTrue(land.count().containsKey(Blocks.DIRT_PATH.toString()), land.count().toString());

            var tag = new NBTTagCompound();
            village.writeToNBT(tag);
            var read = new MapGenVillage.Start();
            assertFalse(read.isSizeableStructure());
            read.readFromNBT(tag);
            assertEquals(village.isSizeableStructure(), read.isSizeableStructure());
        }
        assertTrue(sizeable > 6, sizeable + " of 12");
        assertEquals("Village", MapGenStructureIO.getStructureStartName(new MapGenVillage.Start()));
    }

    private static List<String> boxes(StructureStart start) {
        List<String> out = new ArrayList<>();
        for (var piece : start.getComponents()) out.add(piece.getClass().getSimpleName() + piece.getBoundingBox());
        return out;
    }

    @Test
    void everyHouseIsTheSameWhicheverWayItFaces() {
        for (String kind : KINDS.keySet()) {
            Map<String, Integer> first = null;
            for (var facing : new EnumFacing[] {EnumFacing.NORTH, EnumFacing.EAST, EnumFacing.SOUTH, EnumFacing.WEST}) {
                var land = new Land(Biomes.PLAINS);
                build(kind, land, facing, false);
                var count = land.count();
                assertTrue(count.size() > 3, kind + " " + count);
                if (first == null) first = count;
                assertEquals(first, count, kind + " " + facing);
            }
        }
    }

    @Test
    void theHousesHaveTheirFurniture() {
        for (var facing : new EnumFacing[] {EnumFacing.NORTH, EnumFacing.WEST}) {
            var land = new Land(Biomes.PLAINS);
            var smith = build("House2", land, facing, false);
            assertBlock(Blocks.CHEST, land, smith, 5, 1, 5);
            assertBlock(Blocks.LAVA, land, smith, 7, 1, 5);
            assertBlock(Blocks.IRON_BARS, land, smith, 9, 2, 4);
            assertBlock(Blocks.FURNACE, land, smith, 6, 3, 3);
            assertBlock(Blocks.OAK_FENCE, land, smith, 5, 2, 0);
            land = new Land(Biomes.PLAINS);
            var hall = build("Hall", land, facing, false);
            assertBlock(Blocks.OAK_PRESSURE_PLATE, land, hall, 2, 2, 3);
            assertBlock(Blocks.OAK_FENCE, land, hall, 8, 1, 8);
            assertBlock(Blocks.OAK_DOOR, land, hall, 2, 1, 0);
            assertBlock(Blocks.OAK_DOOR, land, hall, 6, 2, 5);
            assertBlock(Blocks.OAK_STAIRS, land, hall, 4, 6, 2);
            land = new Land(Biomes.PLAINS);
            var large = build("House3", land, facing, false);
            assertBlock(Blocks.OAK_PLANKS, land, large, 4, 6, 3);
            assertBlock(Blocks.OAK_STAIRS, land, large, 4, 6, 7);
            assertBlock(Blocks.OAK_STAIRS, land, large, 7, 5, 9);
            assertBlock(Blocks.GLASS_PANE, land, large, 5, 4, 10);
            land = new Land(Biomes.PLAINS);
            var field = build("Field2", land, facing, false);
            assertBlock(Blocks.WATER, land, field, 3, 0, 4);
            assertBlock(Blocks.FARMLAND, land, field, 5, 0, 4);
        }
    }

    private static void assertBlock(Block expected, Land land, StructureComponent piece, int x, int y, int z) {
        assertSame(expected, land.at(piece, x, y, z).getBlock(), x + " " + y + " " + z + " of " + piece.getClass().getSimpleName() + " " + piece.getCoordBaseMode());
    }

    @Test
    void anInfestedVillageHasNoTorchesAndNoDoors() {
        for (String kind : KINDS.keySet()) {
            var land = new Land(Biomes.PLAINS);
            build(kind, land, EnumFacing.EAST, true);
            for (var state : land.blocks.values()) {
                assertFalse(state.is(Blocks.WALL_TORCH) || state.is(Blocks.TORCH) || state.getBlock() instanceof DoorBlock, kind + " " + state);
            }
        }
    }

    @Test
    void aVillageIsOfItsBiomesBlocks() {
        assertStyle(Biomes.DESERT, Blocks.SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.SANDSTONE, Blocks.SANDSTONE_STAIRS, Blocks.SANDSTONE_STAIRS, Blocks.OAK_FENCE, Blocks.SANDSTONE);
        assertStyle(Biomes.SAVANNA, Blocks.ACACIA_LOG, Blocks.ACACIA_PLANKS, Blocks.ACACIA_LOG, Blocks.ACACIA_STAIRS, Blocks.COBBLESTONE_STAIRS, Blocks.ACACIA_FENCE, Blocks.GRAVEL);
        assertStyle(Biomes.TAIGA, Blocks.SPRUCE_LOG, Blocks.SPRUCE_PLANKS, Blocks.COBBLESTONE, Blocks.SPRUCE_STAIRS, Blocks.COBBLESTONE_STAIRS, Blocks.SPRUCE_FENCE, Blocks.GRAVEL);
        assertStyle(Biomes.PLAINS, Blocks.OAK_LOG, Blocks.OAK_PLANKS, Blocks.COBBLESTONE, Blocks.OAK_STAIRS, Blocks.COBBLESTONE_STAIRS, Blocks.OAK_FENCE, Blocks.GRAVEL);
        // the church and the smithy are of cobblestone whatever the village is of
        var land = new Land(Biomes.DESERT);
        assertBlock(Blocks.COBBLESTONE, land, build("House2", land, EnumFacing.SOUTH, false), 9, 4, 6);
    }

    private static void assertStyle(Biome biome, Block... wanted) {
        Block[] of = {Blocks.OAK_LOG, Blocks.OAK_PLANKS, Blocks.COBBLESTONE, Blocks.OAK_STAIRS, Blocks.COBBLESTONE_STAIRS, Blocks.OAK_FENCE, Blocks.GRAVEL};
        var start = well(biome);
        for (int i = 0; i < of.length; ++i) {
            var got = StatesBridge1122.toModern(start.getBiomeSpecificBlockState(StatesBridge1122.toLegacy(of[i].defaultBlockState())));
            assertSame(wanted[i], got.getBlock(), of[i] + " in " + biome.getBiomeName());
        }
        assertSame(Blocks.OAK_PRESSURE_PLATE, StatesBridge1122.toModern(start.getBiomeSpecificBlockState(StatesBridge1122.toLegacy(Blocks.OAK_PRESSURE_PLATE.defaultBlockState()))).getBlock());
    }

    /** A mod's house. */
    public static final class Shed extends StructureVillagePieces.Village {
        public Shed() {
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox sbb) {
            return true;
        }
    }

    private static final class Sheds implements VillagerRegistry.IVillageCreationHandler {
        @Override
        public StructureVillagePieces.PieceWeight getVillagePieceWeight(Random random, int size) {
            return new StructureVillagePieces.PieceWeight(Shed.class, 1000, 2);
        }

        @Override
        public Class<?> getComponentClass() {
            return Shed.class;
        }

        @Override
        public StructureVillagePieces.Village buildComponent(StructureVillagePieces.PieceWeight weight, StructureVillagePieces.Start start, List<StructureComponent> pieces, Random random,
                int x, int y, int z, EnumFacing facing, int type) {
            var box = StructureBoundingBox.getComponentToAddBoundingBox(x, y, z, 0, 0, 0, 4, 4, 4, facing);
            if (StructureComponent.findIntersecting(pieces, box) != null) return null;
            var shed = new Shed();
            shed.boundingBox = box;
            shed.setCoordBaseMode(facing);
            return shed;
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void aModsHouseStandsInTheVillage() throws ReflectiveOperationException {
        var sheds = new Sheds();
        // registering is only possible while mods load
        var field = VillagerRegistry.class.getDeclaredField("villageCreationHandlers");
        field.setAccessible(true);
        var handlers = (List<VillagerRegistry.IVillageCreationHandler>) field.get(VillagerRegistry.instance());
        handlers.add(sheds);
        try {
            var village = new MapGenVillage.Start(new Land(Biomes.PLAINS), new Random(3), 0, 0, 0);
            assertEquals(2, village.getComponents().stream().filter(p -> p instanceof Shed).count(), boxes(village).toString());
        } finally {
            handlers.remove(sheds);
        }
        assertNull(VillagerRegistry.getVillageComponent(new StructureVillagePieces.PieceWeight(StructureVillagePieces.Torch.class, 1, 1), null, List.of(), new Random(), 0, 0, 0, EnumFacing.NORTH, 0));
    }
}
