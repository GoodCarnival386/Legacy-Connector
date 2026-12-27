package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Locale;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyEnum;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.util.IStringSerializable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** An ore block with its rock as a block state property has no deepslate form for those rocks, whatever its names leave out. */
class OreRockState1122Test {
    @BeforeAll static void start() throws ReflectiveOperationException {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    enum Rock implements IStringSerializable {
        STONE, LIMESTONE, CHALK, SHALE, LIGNITE, RED_GRANITE;

        @Override public String getName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    enum Mineral implements IStringSerializable {
        COPPER, LIGNITE;

        @Override public String getName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private static final class IronOre extends Block {
        static final PropertyEnum<Rock> TYPE = PropertyEnum.create("type", Rock.class);

        IronOre() {
            super(Material.ROCK);
        }

        @Override public BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, TYPE);
        }

        @Override public IBlockState getStateFromMeta(int meta) {
            return getDefaultState().withProperty(TYPE, Rock.values()[meta]);
        }
    }

    private static final class Ores extends Block {
        static final PropertyEnum<Mineral> TYPE = PropertyEnum.create("type", Mineral.class);

        Ores() {
            super(Material.ROCK);
        }

        @Override public BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, TYPE);
        }

        @Override public IBlockState getStateFromMeta(int meta) {
            return getDefaultState().withProperty(TYPE, Mineral.values()[meta]);
        }
    }

    @Test void theStateNamesTheRock() {
        var ore = new IronOre();
        assertFalse(TwinOres1122.stateNamesRock(ore, Rock.STONE.ordinal()), "the same ore in stone keeps its deepslate form");
        for (Rock rock : List.of(Rock.LIMESTONE, Rock.CHALK, Rock.SHALE, Rock.LIGNITE, Rock.RED_GRANITE)) {
            assertTrue(TwinOres1122.stateNamesRock(ore, rock.ordinal()), rock.getName());
        }
    }

    @Test void aMineralAmongMineralsIsNoRock() {
        var ores = new Ores();
        assertFalse(TwinOres1122.stateNamesRock(ores, Mineral.COPPER.ordinal()));
        assertFalse(TwinOres1122.stateNamesRock(ores, Mineral.LIGNITE.ordinal()), "lignite is what is mined here");
    }

    /** Placed deepslate blocks of an earlier build stay ores: those of the block itself and of each block its subtypes were split into. */
    @Test void theDeepslateBlocksOfASplitBlockReadAsItsOres() {
        var blocks = net.minecraft.core.registries.BuiltInRegistries.BLOCK;
        var first = net.minecraft.world.level.block.Blocks.IRON_ORE;
        var second = net.minecraft.world.level.block.Blocks.GOLD_ORE;
        TwinOres1122.skipped(blocks.getKey(first), List.of(new SubtypeBlocks1122.Part(first, null, null), new SubtypeBlocks1122.Part(second, null, null)));
        assertSame(first, blocks.get(blocks.getKey(first).withSuffix("_deepslate")));
        assertSame(second, blocks.get(blocks.getKey(second).withSuffix("_deepslate")));
    }

    @Test void aMetadataWithoutAStateSaysNothing() {
        assertFalse(TwinOres1122.stateNamesRock(new Ores(), 15));
    }
}
