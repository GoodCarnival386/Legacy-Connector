package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyDirection;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyInteger;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ModelResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.ModelLoader;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122PlainBlock;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Registries1122;

/** A model a mod puts for a block state in ModelBakeEvent is drawn by every metadata value that reads as the state, as in 1.12.2. */
class MetaAliasModels1122Test {
    private static final PropertyDirection FACING = PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);

    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
    }

    @Test
    void aStatesModelReachesTheValuesThatReadAsIt() throws Exception {
        // the usual horizontal block: 2 to 5 are saved, everything else reads as north
        var block = new Block(Material.IRON) {
            @Override
            public BlockStateContainer createBlockState() {
                return new BlockStateContainer(this, FACING);
            }

            @Override
            public int getMetaFromState(IBlockState state) {
                return state.getValue(FACING).getIndex();
            }

            @Override
            public IBlockState getStateFromMeta(int meta) {
                EnumFacing facing = meta >= 2 && meta < 6 ? EnumFacing.byIndex(meta) : EnumFacing.NORTH;
                return getDefaultState().withProperty(FACING, facing);
            }
        };
        register(block, "machine");
        try {
            assertEquals(List.of("meta=2", "meta=0", "meta=1", "meta=6", "meta=7", "meta=8", "meta=9", "meta=10", "meta=11", "meta=12", "meta=13", "meta=14", "meta=15"),
                    variants("machine", "facing=north"));
            assertEquals(List.of("meta=3"), variants("machine", "facing=south"));
        } finally {
            Models1122.invalidate();
        }
    }

    @Test
    void aNameOfManyStatesIsWrittenOncePerPlace() throws Exception {
        // a cable: its connections are no metadata, and its state mapper names all its states alike
        var links = PropertyInteger.create("links", 0, 63);
        var block = new Block(Material.IRON) {
            @Override
            public BlockStateContainer createBlockState() {
                return new BlockStateContainer(this, FACING, links);
            }

            @Override
            public int getMetaFromState(IBlockState state) {
                return state.getValue(FACING).getIndex() - 2;
            }

            @Override
            public IBlockState getStateFromMeta(int meta) {
                return getDefaultState().withProperty(FACING, EnumFacing.byIndex(2 + (meta & 3))).withProperty(links, 0);
            }
        };
        var name = new ModelResourceLocation("aliasfixture:cable", "normal");
        ModelLoader.setCustomStateMapper(block, b -> {
            Map<IBlockState, ModelResourceLocation> names = new HashMap<>();
            for (IBlockState state : b.getBlockState().getValidStates()) names.put(state, name);
            return names;
        });
        register(block, "cable");
        try {
            var places = Models1122.modernLocations(name);
            assertEquals(new HashSet<>(places).size(), places.size());
            assertEquals(4, places.stream().map(l -> l.getVariant()).filter(v -> v.matches("meta=[0-3]")).count());
            var models = new HashMap<net.minecraft.client.resources.model.ModelResourceLocation, net.minecraft.client.resources.model.BakedModel>();
            var registry = new BakedRegistry1122(models);
            registry.putObject(name, Models1122.unbaked());
            registry.putObject(name, Models1122.unbaked());
            assertEquals(2 * places.size(), registry.replaced);
            assertEquals(new HashSet<>(places), models.keySet());
            assertEquals(1, new HashSet<>(models.values()).size());
            assertEquals(Map.of(), registry.stateModels);
        } finally {
            Models1122.invalidate();
        }
    }

    /** As Ender IO's machines: the mod's smart model takes the place of the stored state only, its item draws the plain model of a render part. */
    @Test
    void aStateThatLooksLikeTheStoredOneKeepsItsLookWhenTheStoredOnesModelIsReplaced() throws Exception {
        var part = PropertyInteger.create("part", 0, 3);
        var block = new Block(Material.IRON) {
            @Override
            public BlockStateContainer createBlockState() {
                return new BlockStateContainer(this, part);
            }

            @Override
            public int getMetaFromState(IBlockState state) {
                return 0;
            }

            @Override
            public IBlockState getStateFromMeta(int meta) {
                return getDefaultState().withProperty(part, 0);
            }
        };
        register(block, "spawner");
        var likeMeta = org.kylebeep.legacyconnector.v1_12_2.Assets1122.class.getDeclaredField("likeMeta");
        likeMeta.setAccessible(true);
        Object known = likeMeta.get(null);
        try {
            likeMeta.set(null, java.util.Set.of("aliasfixture:spawner#part=1", "aliasfixture:spawner#part=2"));
            var cube = Models1122.modern(Models1122.unbaked());
            var smart = new net.neoforged.neoforge.client.model.BakedModelWrapper<net.minecraft.client.resources.model.BakedModel>(cube) {};
            var shape = new net.neoforged.neoforge.client.model.BakedModelWrapper<net.minecraft.client.resources.model.BakedModel>(cube) {};
            var models = new HashMap<net.minecraft.client.resources.model.ModelResourceLocation, net.minecraft.client.resources.model.BakedModel>();
            for (var place : Models1122.modernLocations(new ModelResourceLocation("aliasfixture:spawner", "part=0"))) models.put(place, cube);
            var registry = new BakedRegistry1122(models);
            registry.putObject(new ModelResourceLocation("aliasfixture:spawner", "part=0"), Models1122.legacy(smart));
            registry.putObject(new ModelResourceLocation("aliasfixture:spawner", "part=2"), Models1122.legacy(shape));
            assertEquals(java.util.Set.of(smart), new HashSet<>(models.values()));
            assertEquals(Models1122.legacy(smart), registry.getObject(new ModelResourceLocation("aliasfixture:spawner", "part=0")));
            assertEquals(Models1122.legacy(cube), registry.getObject(new ModelResourceLocation("aliasfixture:spawner", "part=1")));
            Models1122.setBakedLooks(registry.stateModels, registry.keptLooks());
            IBlockState stored = block.getDefaultState();
            assertEquals(Models1122.legacy(cube), Models1122.stateModel(stored.withProperty(part, 1)));
            assertEquals(Models1122.legacy(shape), Models1122.stateModel(stored.withProperty(part, 2)));
            // not said to look like the stored state: the stored state's model draws it, as before
            org.junit.jupiter.api.Assertions.assertNull(Models1122.stateModel(stored.withProperty(part, 3)));
        } finally {
            likeMeta.set(null, known);
            Models1122.setBakedLooks(Map.of(), Map.of());
            Models1122.invalidate();
        }
    }

    private static void register(Block block, String path) throws Exception {
        block.setRegistryName(new ResourceLocation("aliasfixture", path));
        var registry = net.minecraft.core.registries.BuiltInRegistries.BLOCK;
        var id = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("aliasfixture", path);
        var frozen = net.minecraft.core.MappedRegistry.class.getDeclaredField("frozen");
        frozen.setAccessible(true);
        boolean wasFrozen = frozen.getBoolean(registry);
        try {
            frozen.setBoolean(registry, false);
            block.mcc$modern = net.minecraft.core.Registry.register(registry, id, new Legacy1122PlainBlock(block, net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()));
        } finally {
            frozen.setBoolean(registry, wasFrozen);
        }
        Registries1122.BLOCKS.registerVanilla(block);
        Models1122.invalidate();
    }

    private static List<String> variants(String path, String name) {
        return Models1122.modernLocations(new ModelResourceLocation("aliasfixture:" + path, name)).stream().map(l -> l.getVariant()).toList();
    }
}
