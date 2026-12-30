package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** The crosshair found every entity of the old game a tenth of a block beyond its box, 1.2.5 to 1.7.10 (Entity.getCollisionBorderSize in their bytecode). */
class AimBorder1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
    }

    public static class Plain extends Entity {
        public Plain() {
            super((legacyconnector.v1_7_10.net.minecraft.world.World) null);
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

    @ParameterizedTest
    @ValueSource(classes = {LegacyEntityHost.class, LegacyItemHost.class, LegacyMobHost.class, LegacyProjectileHost.class})
    void theCrosshairFindsItATenthOfABlockBeyondItsBox(Class<? extends net.minecraft.world.entity.Entity> type) throws Exception {
        assertEquals(0.1F, border(type, Plain.class));
        assertEquals(0.75F, border(type, Wide.class), "a mod's own");
    }

    private static float border(Class<? extends net.minecraft.world.entity.Entity> type, Class<? extends Entity> legacy) throws Exception {
        var host = Allocated.of(type);
        Allocated.set(host, type, "legacy", Allocated.of(legacy));
        return host.getPickRadius();
    }

    /** A mob of several hit boxes. */
    public static class Whole extends Plain {
        static Entity part;

        @Override
        public Entity[] getParts() {
            return new Entity[] {part};
        }
    }

    @ParameterizedTest
    @ValueSource(classes = {Plain.class, Wide.class})
    void aHitBoxOfABiggerMobHasItsOwnBorder(Class<? extends Entity> type) throws Exception {
        Whole.part = Allocated.of(type);
        try {
            assertEquals(type == Wide.class ? 0.75F : 0.1F, Allocated.part(LegacyHosts.parts(Allocated.of(Whole.class)).get(0)).getPickRadius());
        } finally {
            Whole.part = null;
        }
    }
}
