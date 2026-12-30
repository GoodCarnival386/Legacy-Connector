package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockBush;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_12_2.net.minecraftforge.common.EnumPlantType;
import legacyconnector.v1_12_2.net.minecraftforge.common.IPlantable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.OldCrop;

/** 1.12.2's BlockFarmland.hasCrops: dry farmland stays under a plant it sustains. */
class FarmlandPlants1122Test {
    /** A block that calls itself a plant of the kind. */
    private static final class Plant extends Block implements IPlantable {
        private final EnumPlantType type;

        Plant(EnumPlantType type) {
            super(Material.PLANTS);
            this.type = type;
        }

        @Override
        public EnumPlantType getPlantType(IBlockAccess world, BlockPos pos) {
            return type;
        }

        @Override
        public IBlockState getPlant(IBlockAccess world, BlockPos pos) {
            return getDefaultState();
        }
    }

    /** A plant that reads the world it stands in. */
    private static final class Asking extends BlockBush {
        @Override
        public EnumPlantType getPlantType(IBlockAccess world, BlockPos pos) {
            return world.isAirBlock(pos) ? EnumPlantType.Crop : EnumPlantType.Nether;
        }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    @Test
    void cropsAndFieldPlantsKeepIt() {
        assertTrue(ToolTags1122.keepsFarmland(new OldCrop()));
        assertTrue(ToolTags1122.keepsFarmland(new Plant(EnumPlantType.Crop)));
        assertTrue(ToolTags1122.keepsFarmland(new Plant(EnumPlantType.Plains)));
        assertTrue(ToolTags1122.keepsFarmland(new Asking()));
    }

    @Test
    void othersDoNot() {
        assertFalse(ToolTags1122.keepsFarmland(new Plant(EnumPlantType.Desert)));
        assertFalse(ToolTags1122.keepsFarmland(new Plant(EnumPlantType.Water)));
        assertFalse(ToolTags1122.keepsFarmland(new Plant(EnumPlantType.Cave)));
        assertFalse(ToolTags1122.keepsFarmland(new Block(Material.PLANTS)));
    }
}
