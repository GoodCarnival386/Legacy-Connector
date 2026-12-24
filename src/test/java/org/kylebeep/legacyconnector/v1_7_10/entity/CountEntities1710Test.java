package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.entity.EnumCreatureType;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityCow;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** World.countEntities asks each entity what it counts as, and leaves out the mobs that never despawn when it counts a class. */
class CountEntities1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    static class MyCow extends EntityCow {
        boolean stays;

        private MyCow() {
            super((World) null);
        }

        @Override
        public boolean isNoDespawnRequired() {
            return stays;
        }
    }

    /** A cow by class that says it is a monster. */
    static class MadCow extends MyCow {
        @Override
        public boolean isCreatureType(EnumCreatureType type, boolean forSpawnCount) {
            return type == EnumCreatureType.monster;
        }
    }

    @Test
    void theEntityAnswers() throws ReflectiveOperationException {
        var all = List.of(Allocated.of(MyCow.class), Allocated.of(MadCow.class));
        assertEquals(1, World.mcc$count(all, EnumCreatureType.creature, false));
        assertEquals(1, World.mcc$count(all, EnumCreatureType.monster, true));
    }

    @Test
    void theOnesThatStayAreNotCounted() throws ReflectiveOperationException {
        var stays = Allocated.of(MyCow.class);
        stays.stays = true;
        assertEquals(1, World.mcc$count(List.of(Allocated.of(MyCow.class), stays), EntityCow.class));
    }
}
