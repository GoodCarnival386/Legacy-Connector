package org.kylepitcock.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import testmod1122.SuperCaller;

/** Hooks the host asks of a mod's entity, each with an override that calls {@code super}: asked once, answered by the game, never the host again. */
class HookSuperCalls1122Test {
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
    void theMiddleClick() throws ReflectiveOperationException {
        var legacy = at(0);
        assertNull(legacy.mcc$entity.getPickResult());
        assertEquals(Map.of("getPickedResult", 1), legacy.asked);
    }

    @Test
    void theRiderIsPlaced() throws ReflectiveOperationException {
        var mount = at(0);
        var rider = at(5);
        set(net.minecraft.world.entity.Entity.class, "passengers", mount.mcc$entity, ImmutableList.of(rider.mcc$entity));
        ((Host) mount.mcc$entity).place(rider.mcc$entity);
        assertEquals(Map.of("updateRiderPosition", 1), mount.asked);
        assertEquals(0, rider.mcc$entity.getX(), 1.0E-6);
        assertTrue(rider.mcc$entity.getY() > 64, "above the mount: " + rider.mcc$entity.getY());
    }

    @Test
    void thePiston() throws ReflectiveOperationException {
        var legacy = at(0);
        assertEquals(net.minecraft.world.level.material.PushReaction.NORMAL, legacy.mcc$entity.getPistonPushReaction());
        assertEquals(Map.of("getPushReaction", 1), legacy.asked);
    }

    @Test
    void thePlayersHit() throws ReflectiveOperationException {
        var legacy = at(0);
        assertTrue(legacy.mcc$entity.isAttackable());
        assertEquals(Map.of("canBeAttackedWithItem", 1), legacy.asked);
    }

    @Test
    void theExplosion() throws ReflectiveOperationException {
        var legacy = at(0);
        assertFalse(legacy.mcc$entity.ignoreExplosion(null));
        assertEquals(Map.of("isImmuneToExplosions", 1), legacy.asked);
    }

    @Test
    void theInvulnerableFlag() throws ReflectiveOperationException {
        var legacy = at(0);
        assertFalse(legacy.mcc$entity.isInvulnerable());
        assertEquals(Map.of("getIsInvulnerable", 1), legacy.asked);
    }

    @Test
    void thePositionFromTheServer() throws ReflectiveOperationException {
        var legacy = at(0);
        legacy.mcc$entity.lerpTo(3, 64, 1, 90, 0, 3);
        assertEquals(Map.of("setPositionAndRotationDirect", 1), legacy.asked);
        assertEquals(new Vec3(3, 64, 1), legacy.mcc$entity.position());
    }

    @Test
    void theStatusEvent() throws ReflectiveOperationException {
        var legacy = at(0);
        legacy.mcc$entity.handleEntityEvent((byte) 100);
        assertEquals(Map.of("handleStatusUpdate", 1), legacy.asked);
    }

    private static SuperCaller at(double x) throws ReflectiveOperationException {
        var unsafeField = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        // no level, no constructor: only what the hooks read
        var host = (Host) ((sun.misc.Unsafe) unsafeField.get(null)).allocateInstance(Host.class);
        var modern = net.minecraft.world.entity.Entity.class;
        set(modern, "position", host, new Vec3(x, 64, 0));
        set(modern, "blockPosition", host, net.minecraft.core.BlockPos.containing(x, 64, 0));
        set(modern, "chunkPosition", host, new net.minecraft.world.level.ChunkPos(0, 0));
        set(modern, "levelCallback", host, net.minecraft.world.level.entity.EntityInLevelCallback.NULL);
        set(modern, "deltaMovement", host, Vec3.ZERO);
        set(modern, "dimensions", host, net.minecraft.world.entity.EntityDimensions.fixed(1, 1));
        set(modern, "passengers", host, ImmutableList.of());
        var legacy = new SuperCaller(host);
        set(EntityHost1122.class, "legacy", host, legacy);
        legacy.mcc$markHosted(); // as when it spawns
        EntityBridge1122.bind(legacy, host);
        return legacy;
    }

    private static void set(Class<?> owner, String field, Object target, Object value) throws ReflectiveOperationException {
        var f = owner.getDeclaredField(field);
        f.setAccessible(true);
        f.set(target, value);
    }

    private static final class Host extends EntityHost1122 {
        private Host(net.minecraft.world.entity.EntityType<? extends EntityHost1122> type, net.minecraft.world.level.Level level, Entity legacy) {
            super(type, level, legacy);
        }

        @Override
        public boolean isPushable() {
            return true;
        }

        void place(net.minecraft.world.entity.Entity rider) {
            positionRider(rider, net.minecraft.world.entity.Entity::setPos);
        }
    }
}
