package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyDirection;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ModelResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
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
        block.setRegistryName(new ResourceLocation("aliasfixture", "machine"));
        var registry = net.minecraft.core.registries.BuiltInRegistries.BLOCK;
        var id = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("aliasfixture", "machine");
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
        try {
            assertEquals(List.of("meta=2", "meta=0", "meta=1", "meta=6", "meta=7", "meta=8", "meta=9", "meta=10", "meta=11", "meta=12", "meta=13", "meta=14", "meta=15"),
                    variants("facing=north"));
            assertEquals(List.of("meta=3"), variants("facing=south"));
        } finally {
            Models1122.invalidate();
        }
    }

    private static List<String> variants(String name) {
        return Models1122.modernLocations(new ModelResourceLocation("aliasfixture:machine", name)).stream().map(l -> l.getVariant()).toList();
    }
}
