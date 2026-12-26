package org.kylebeep.legacyconnector.v1_12_2.adapter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.BlockFluidClassic;
import org.junit.jupiter.api.Test;

/** Only a mod's own {@code modifyAcceleration} is called; the layer's fluid flow is the modern fluid's work. */
class FluidAcceleration1122Test {
    abstract static class Plain extends BlockFluidClassic {
        Plain() {
            super(null, (legacyconnector.v1_12_2.net.minecraft.block.material.Material) null);
        }
    }

    abstract static class Amber extends Plain {
        @Override
        public Vec3d modifyAcceleration(World world, BlockPos pos, Entity entity, Vec3d motion) {
            return motion;
        }
    }

    abstract static class StrongAmber extends Amber {
    }

    private static boolean own(Class<?> block) {
        return Legacy1122BlockCore.modDeclares(block, "modifyAcceleration", World.class, BlockPos.class, Entity.class, Vec3d.class);
    }

    @Test
    void onlyTheModsOwnCounts() {
        assertFalse(own(Plain.class));
        assertTrue(own(Amber.class));
        assertTrue(own(StrongAmber.class));
    }
}
