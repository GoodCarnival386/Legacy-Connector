package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.projectile.ProjectileHelper;
import legacyconnector.v1_12_2.net.minecraft.util.math.RayTraceResult;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.Animals1122;

/** What a 1.12.2 projectile meets on its way (rules read from ProjectileHelper.forwardsRaycast of 1.12.2). */
class ForwardsRaycast1122Test {
    private BlocksLevel level;
    private Entity ball;
    private Entity mob;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @BeforeEach
    void aMobInTheWay() throws ReflectiveOperationException {
        level = BlocksLevel.of(Map.of()).withWorldData();
        ball = HostedMob1122.in(Animals1122.Chicken.class, level);
        mob = HostedMob1122.in(Animals1122.Cow.class, level);
        ball.mcc$entity.setPos(0.5, 64.5, 0.5);
        ball.mcc$entity.setDeltaMovement(0.0, 0.0, 4.0);
        mob.mcc$entity.setPos(0.5, 64.0, 3.5);
    }

    private static RayTraceResult ray(Entity ball, boolean exclusionOver, Entity shooter) {
        return ProjectileHelper.forwardsRaycast(ball, true, exclusionOver, shooter);
    }

    @Test
    void aMobIsHit() {
        var hit = ray(ball, false, null);
        assertNotNull(hit);
        assertEquals(RayTraceResult.Type.ENTITY, hit.typeOfHit);
        assertSame(mob, hit.entityHit);
        assertNull(ProjectileHelper.forwardsRaycast(ball, false, false, null), "entities are not asked for");
    }

    @Test
    void theShooterIsHitOnlyOnceTheExclusionIsOver() {
        assertNull(ray(ball, false, mob));
        ball.mcc$entity.tickCount = 100;
        assertNull(ray(ball, false, mob), "the projectile's age does not matter, only what the caller says");
        assertSame(mob, ray(ball, true, mob).entityHit);
    }

    @Test
    void anEntityWithoutCollisionIsPassed() {
        mob.mcc$entity.noPhysics = true;
        assertNull(ray(ball, false, null));
    }

    @Test
    void aWallBeforeTheMobIsHitInstead() {
        level.put(new BlockPos(0, 64, 2), Blocks.STONE.defaultBlockState());
        assertEquals(RayTraceResult.Type.BLOCK, ray(ball, false, null).typeOfHit);
    }
}
