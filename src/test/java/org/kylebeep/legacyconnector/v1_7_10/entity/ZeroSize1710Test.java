package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.bridge.EntityBridge;

/** An entity whose constructor sets the size 0 x 0 (a magic burst drawn by its particles alone) has no box. */
class ZeroSize1710Test {
    @BeforeAll
    static void game() throws Exception {
        GameForTests.living();
    }

    @Test
    void aSizeOfNothingIsKept() throws Exception {
        var modern = thing(Burst.class).mcc$entity;
        assertEquals(0F, modern.getBbWidth());
        assertEquals(0F, modern.getBbHeight());
        assertEquals(0D, modern.getBoundingBox().getSize(), "nothing of it is drawn or hit");
    }

    @Test
    void anEntityCanShrinkToNothingAndGrowAgain() throws Exception {
        var legacy = (Burst) thing(Burst.class);
        legacy.sized(2, 3);
        assertEquals(2F, legacy.mcc$entity.getBbWidth());
        assertEquals(3F, legacy.mcc$entity.getBbHeight());
        legacy.sized(0, 0);
        assertEquals(0F, legacy.mcc$entity.getBbWidth());
    }

    private static Entity thing(Class<? extends Entity> type) throws Exception {
        var level = BlocksLevel.of(Map.of());
        var host = new Host(level);
        var legacy = LegacyHosts.construct(type, host, level);
        assertNotNull(legacy, "constructed");
        Allocated.set(host, LegacyEntityHost.class, "legacy", legacy);
        EntityBridge.bind(legacy, host);
        return legacy;
    }

    private static final class Host extends LegacyEntityHost implements org.kylebeep.legacyconnector.core.perf.LegacySlot {
        /** The mixin that gives entities their view slot is not applied in a unit test. */
        private Object view;

        @SuppressWarnings({"unchecked", "rawtypes"})
        private Host(Level level) {
            super((EntityType) EntityType.END_CRYSTAL, level, null); // a type with a size of its own, as every mod entity's has
        }

        @Override
        public Object legacyconnector$slot1710() {
            return view;
        }

        @Override
        public void legacyconnector$setSlot1710(Object value) {
            view = value;
        }
    }

    public static class Burst extends Entity {
        public Burst(World world) {
            super(world);
            setSize(0, 0);
        }

        void sized(float width, float height) {
            setSize(width, height);
        }
    }
}
