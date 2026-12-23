package org.kylepitcock.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.common.collect.ImmutableList;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.LoadingModList;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.EntityBridge1122;

/** A mod entity's override that calls {@code super} reaches the game's own behaviour, not its host again: the client overflowed its stack on the first velocity packet. */
class HostSuperCalls1122Test {
    @BeforeAll
    static void bootstrap() throws ReflectiveOperationException {
        var dist = FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, Dist.CLIENT);
        LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void aVelocityFromTheServerIsSetOnce() throws ReflectiveOperationException {
        var legacy = at(0, 0);
        legacy.mcc$entity.lerpMotion(0.5, 0.25, -1);
        assertEquals(1, legacy.velocities);
        assertEquals(new Vec3(0.5, 0.25, -1), legacy.mcc$entity.getDeltaMovement());
    }

    @Test
    void aCollisionPushesBothApart() throws ReflectiveOperationException {
        var left = at(0, 0);
        var right = at(0.5, 0);
        left.mcc$entity.push(right.mcc$entity);
        assertEquals(1, left.collisions);
        assertTrue(left.mcc$entity.getDeltaMovement().x < 0, "pushed away: " + left.mcc$entity.getDeltaMovement());
        assertTrue(right.mcc$entity.getDeltaMovement().x > 0, "pushed away: " + right.mcc$entity.getDeltaMovement());
    }

    @Test
    void theControllingPassengerOfTheBaseClassIsNobody() throws ReflectiveOperationException {
        assertNull(at(0, 0).getControllingPassenger());
    }

    private static Calling at(double x, double z) throws ReflectiveOperationException {
        var unsafeField = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        // no level, no constructor: only what the three methods read
        var host = (Pushed) ((sun.misc.Unsafe) unsafeField.get(null)).allocateInstance(Pushed.class);
        set(net.minecraft.world.entity.Entity.class, "position", host, new Vec3(x, 64, z));
        set(net.minecraft.world.entity.Entity.class, "deltaMovement", host, Vec3.ZERO);
        set(net.minecraft.world.entity.Entity.class, "passengers", host, ImmutableList.of());
        var legacy = new Calling(host);
        set(EntityHost1122.class, "legacy", host, legacy);
        EntityBridge1122.bind(legacy, host);
        return legacy;
    }

    private static void set(Class<?> owner, String field, Object target, Object value) throws ReflectiveOperationException {
        var f = owner.getDeclaredField(field);
        f.setAccessible(true);
        f.set(target, value);
    }

    private static final class Pushed extends EntityHost1122 {
        private Pushed(net.minecraft.world.entity.EntityType<? extends EntityHost1122> type, net.minecraft.world.level.Level level, Entity legacy) {
            super(type, level, legacy);
        }

        @Override
        public boolean isPushable() {
            return true;
        }
    }

    private static final class Calling extends Entity {
        private int velocities, collisions;

        private Calling(net.minecraft.world.entity.Entity modern) {
            super(modern);
        }

        @Override
        public void setVelocity(double x, double y, double z) {
            velocities++;
            super.setVelocity(x, y, z);
        }

        @Override
        public void applyEntityCollision(Entity other) {
            collisions++;
            super.applyEntityCollision(other);
        }

        @Override
        public Entity getControllingPassenger() {
            return super.getControllingPassenger();
        }
    }
}
