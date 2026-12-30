package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyEnum;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.util.IStringSerializable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** An ore block with its rock as a block state property has no deepslate form for those rocks, whatever its names leave out. */
class OreRockState1122Test {
    @BeforeAll static void start() {
        GameForTests.boot();
    }

    private static final Item SUBTYPE_ITEM = new Item() {
        @Override public int getMetadata(int damage) { return damage; }
    };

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

        @Override public int damageDropped(IBlockState state) {
            return 0; // all host rocks drop the same mineral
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
        assertFalse(TwinOres1122.stateNamesRock(ore, SUBTYPE_ITEM, Rock.STONE.ordinal()), "the same ore in stone keeps its deepslate form");
        for (Rock rock : List.of(Rock.LIMESTONE, Rock.CHALK, Rock.SHALE, Rock.LIGNITE, Rock.RED_GRANITE)) {
            assertTrue(TwinOres1122.stateNamesRock(ore, SUBTYPE_ITEM, rock.ordinal()), rock.getName());
        }
    }

    @Test void aMineralAmongMineralsIsNoRock() {
        var ores = new Ores();
        assertFalse(TwinOres1122.stateNamesRock(ores, SUBTYPE_ITEM, Mineral.COPPER.ordinal()));
        assertFalse(TwinOres1122.stateNamesRock(ores, SUBTYPE_ITEM, Mineral.LIGNITE.ordinal()), "lignite is what is mined here");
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
        assertFalse(TwinOres1122.stateNamesRock(new Ores(), SUBTYPE_ITEM, 15));
        assertFalse(TwinOres1122.stateNamesRock(new Ores(), new Item() {
            @Override public int getMetadata(int damage) { throw new IllegalArgumentException("no placement metadata"); }
        }, 0), "a failing item callback leaves classification to the names");
    }

    @Test void worldgenChecksThePlacedRockEvenWhenDifferentStatesDropTheSameMineral() {
        var ore = new IronOre();
        assertTrue(TwinOres1122.canPlaceTwin(ore, Rock.STONE.ordinal(), Set.of(0)));
        assertFalse(TwinOres1122.canPlaceTwin(ore, Rock.CHALK.ordinal(), Set.of(0)));
        assertFalse(TwinOres1122.canPlaceTwin(ore, Rock.CHALK.ordinal(), Set.of()), "an unrestricted item list does not make chalk into stone");
        assertFalse(TwinOres1122.canPlaceTwin(ore, 15, Set.of(0)));
    }
}
