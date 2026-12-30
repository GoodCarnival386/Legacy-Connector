package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityItem;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;

/** 1.12.2 asked {@code canDropLoot} for loot and experience: no child drops any, whether or not the mod's class has the method itself. */
class ChildDrops1122Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    abstract static class Calf extends EntityLiving {
        Calf() {
            super((legacyconnector.v1_12_2.net.minecraft.world.World) null);
        }

        @Override
        public boolean isChild() {
            return true;
        }
    }

    static class Cow extends Calf {
        @Override
        public boolean isChild() {
            return false;
        }
    }

    static class Imp extends Calf {
        @Override
        public boolean canDropLoot() {
            return true;
        }
    }

    static class PlainCalf extends Calf {
    }

    @Test
    void aChildDropsNothingUnlessItsClassSaysSo() throws ReflectiveOperationException {
        assertEquals(false, HostForwards1122.dropsLoot(Allocated.of(PlainCalf.class)));
        assertEquals(true, HostForwards1122.dropsLoot(Allocated.of(Cow.class)));
        assertEquals(true, HostForwards1122.dropsLoot(Allocated.of(Imp.class)));
        assertNull(HostForwards1122.dropsLoot(Allocated.of(EntityItem.class)), "not a living thing");
    }
}
