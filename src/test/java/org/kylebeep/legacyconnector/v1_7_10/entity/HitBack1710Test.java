package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntityLargeFireball;
import legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntitySmallFireball;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.bridge.EntityBridge;
import testmod1710.Trail1710;

/** The game's own fireball, shot by a mod's mob, can be aimed at and hit back (#644). */
class HitBack1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
    }

    private static final class ShotHost extends LegacyProjectileHost implements org.kylebeep.legacyconnector.core.perf.LegacySlot {
        private Object view;

        @SuppressWarnings({"unchecked", "rawtypes"})
        ShotHost(Level level) {
            super((EntityType) EntityType.FIREBALL, level, null);
        }

        @Override
        public void mcc$setSize(float width, float height) {}

        @Override
        public Object legacyconnector$slot1710() {
            return view;
        }

        @Override
        public void legacyconnector$setSlot1710(Object value) {
            view = value;
        }
    }

    private static ShotHost shot(Class<? extends Entity> type) throws ReflectiveOperationException {
        ShotHost host = new ShotHost(BlocksLevel.of(Map.of()));
        var legacy = LegacyHosts.construct(type, host, host.level());
        assertNotNull(legacy, "constructed");
        Allocated.set(host, LegacyProjectileHost.class, "legacy", legacy);
        EntityBridge.bind(legacy, host);
        return host;
    }

    @Test
    void theGamesFireballIsATargetAndAnEffectIsNot() throws ReflectiveOperationException {
        ShotHost fireball = shot(EntityLargeFireball.class);
        assertTrue(fireball.isPickable());
        assertTrue(fireball.isAttackable());
        assertEquals(1.0F, fireball.getPickRadius(), "getCollisionBorderSize of 1.7.10's EntityFireball");
        assertFalse(shot(EntitySmallFireball.class).isPickable(), "a blaze's is none in 1.7.10 either");
        assertFalse(shot(Trail1710.class).isPickable());
    }
}
