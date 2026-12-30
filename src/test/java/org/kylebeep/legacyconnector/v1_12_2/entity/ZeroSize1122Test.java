package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** An entity whose constructor sets the size 0 x 0 (a magic burst drawn by its particles alone) has no box; the game draws an entity without a renderer as its box. */
class ZeroSize1122Test {
    @BeforeAll
    static void game() throws Exception {
        GameForTests.living();
    }

    @Test
    void aSizeOfNothingIsKept() throws Exception {
        var modern = HostedMob1122.thing(Burst.class, BlocksLevel.of(Map.of()).withWorldData(), net.minecraft.world.entity.EntityType.END_CRYSTAL).mcc$entity;
        assertEquals(0F, modern.getBbWidth());
        assertEquals(0F, modern.getBbHeight());
        assertEquals(0D, modern.getBoundingBox().getSize(), "nothing of it is drawn or hit");
    }

    @Test
    void anEntityCanShrinkToNothingAndGrowAgain() throws Exception {
        var legacy = HostedMob1122.thing(Grown.class, BlocksLevel.of(Map.of()).withWorldData(), net.minecraft.world.entity.EntityType.END_CRYSTAL);
        assertEquals(0.5F, legacy.mcc$entity.getBbWidth());
        legacy.sized(0, 0);
        assertEquals(0F, legacy.mcc$entity.getBbWidth());
        legacy.sized(2, 3);
        assertEquals(2F, legacy.mcc$entity.getBbWidth());
        assertEquals(3F, legacy.mcc$entity.getBbHeight());
    }

    @Test
    void aMobWithoutASizeOfItsOwnIsNoPoint() throws Exception {
        var mob = HostedMob1122.of(PlainMob.class).mcc$entity;
        assertTrue(mob.getBbWidth() > 0 && mob.getBbHeight() > 0, "a mob that sets nothing: " + mob.getBbWidth() + " x " + mob.getBbHeight());
    }

    public static class Plain extends Entity {
        public Plain(World world) {
            super(world);
        }
    }

    public static class Burst extends Plain {
        public Burst(World world) {
            super(world);
            setSize(0, 0);
        }
    }

    public static class Grown extends Plain {
        public Grown(World world) {
            super(world);
            setSize(0.5F, 0.5F);
        }

        void sized(float width, float height) {
            setSize(width, height);
        }
    }

    public static class PlainMob extends legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving {
        public PlainMob(World world) {
            super(world);
        }
    }
}
