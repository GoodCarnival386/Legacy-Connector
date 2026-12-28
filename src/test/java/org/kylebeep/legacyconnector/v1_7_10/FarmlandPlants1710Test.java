package org.kylebeep.legacyconnector.v1_7_10;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_7_10.net.minecraftforge.common.EnumPlantType;
import legacyconnector.v1_7_10.net.minecraftforge.common.IPlantable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.OwnKinds1710;

/** 1.7.10's BlockFarmland.func_149822_e: dry farmland stays under a plant it sustains. */
class FarmlandPlants1710Test {
    /** A block that calls itself a plant of the kind. */
    private static final class Plant extends Block implements IPlantable {
        private final EnumPlantType type;

        Plant(EnumPlantType type) {
            super(Material.plants);
            this.type = type;
        }

        @Override
        public EnumPlantType getPlantType(IBlockAccess world, int x, int y, int z) {
            return type;
        }

        @Override
        public Block getPlant(IBlockAccess world, int x, int y, int z) {
            return this;
        }

        @Override
        public int getPlantMetadata(IBlockAccess world, int x, int y, int z) {
            return 0;
        }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    @Test
    void cropsAndFieldPlantsKeepIt() {
        assertTrue(Data1710.keepsFarmland(new OwnKinds1710.Crop()));
        assertTrue(Data1710.keepsFarmland(new Plant(EnumPlantType.Crop)));
        assertTrue(Data1710.keepsFarmland(new Plant(EnumPlantType.Plains)));
    }

    @Test
    void othersDoNot() {
        assertFalse(Data1710.keepsFarmland(new Plant(EnumPlantType.Desert)));
        assertFalse(Data1710.keepsFarmland(new Plant(EnumPlantType.Nether)));
        assertFalse(Data1710.keepsFarmland(new Plant(EnumPlantType.Cave)));
    }
}
