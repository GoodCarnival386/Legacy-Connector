package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.12.2 had no border around an entity's box unless a mod gave it one (Entity.getCollisionBorderSize in its bytecode). */
class AimBorder1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
    }

    public static class Plain extends Entity {
        static Entity part;

        public Plain() {
            super((legacyconnector.v1_12_2.net.minecraft.world.World) null);
        }

        @Override
        public Entity[] getParts() {
            return new Entity[] {part};
        }

        @Override
        public void entityInit() {}

        @Override
        public void readEntityFromNBT(NBTTagCompound tag) {}

        @Override
        public void writeEntityToNBT(NBTTagCompound tag) {}
    }

    public static class Wide extends Plain {
        @Override
        public float getCollisionBorderSize() {
            return 0.75F;
        }
    }

    @Test
    void aHitBoxOfABiggerMobHasItsOwnBorder() throws Exception {
        assertEquals(0.0F, border(Plain.class));
        assertEquals(0.75F, border(Wide.class), "a mod's own");
    }

    private static float border(Class<? extends Entity> type) throws Exception {
        Plain.part = Allocated.of(type);
        try {
            return Allocated.part(Hosts1122.parts(Allocated.of(Plain.class)).get(0)).getPickRadius();
        } finally {
            Plain.part = null;
        }
    }
}
