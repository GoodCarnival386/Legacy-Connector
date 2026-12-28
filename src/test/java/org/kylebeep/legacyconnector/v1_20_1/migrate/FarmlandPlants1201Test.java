package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_20_1.net.minecraftforge.common.IPlantable;
import legacyconnector.v1_20_1.net.minecraftforge.common.PlantType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The farmland of Forge 1.13.2 to 1.20.1: dry, it stays under a plant it sustains. */
class FarmlandPlants1201Test {
    private static final class Plant extends Block implements IPlantable {
        private final PlantType type;

        Plant(PlantType type) {
            super(BlockBehaviour.Properties.of());
            this.type = type;
        }

        @Override
        public PlantType getPlantType(BlockGetter level, BlockPos pos) {
            return type;
        }
    }

    @BeforeAll
    static void boot() throws ReflectiveOperationException {
        ImmediateWithBuffers1201Test.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    @Test
    void cropsAndFieldPlantsKeepIt() {
        assertTrue(FarmlandPlants1201.keepsFarmland(new Plant(PlantType.CROP)));
        assertTrue(FarmlandPlants1201.keepsFarmland(new Plant(PlantType.PLAINS)));
    }

    @Test
    void othersDoNot() {
        assertFalse(FarmlandPlants1201.keepsFarmland(new Plant(PlantType.NETHER)));
        assertFalse(FarmlandPlants1201.keepsFarmland(new Plant(PlantType.WATER)));
        assertFalse(FarmlandPlants1201.keepsFarmland(new Block(BlockBehaviour.Properties.of())));
    }
}
