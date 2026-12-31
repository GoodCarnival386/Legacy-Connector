package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_12_2.net.minecraft.entity.projectile.EntityArrow;
import legacyconnector.v1_12_2.net.minecraft.util.DamageSource;
import legacyconnector.v1_12_2.net.minecraft.util.math.RayTraceResult;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.world.damagesource.DamageTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** The hit of a 1.12.2 mod's own arrow is an arrow's hit, by whoever shot it. */
class ArrowHits1122Test {
    @BeforeAll
    static void game() {
        GameForTests.living();
    }

    public static class Dart extends EntityArrow {
        public Dart(World world) {
            super(world);
        }

        void hit(Entity target) {
            onHit(new RayTraceResult(target));
        }
    }

    public static class Target extends EntityLiving {
        DamageSource last;

        public Target(World world) {
            super(world);
        }

        @Override
        public boolean attackEntityFrom(DamageSource source, float amount) {
            last = source;
            return false;
        }
    }

    @Test
    void itIsAnArrowsHit() throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of()).withWorldData().withDamage();
        var dart = HostedMob1122.thing(Dart.class, level);
        var shooter = HostedMob1122.in(Target.class, level);
        var target = HostedMob1122.in(Target.class, level);
        Entity.mcc$set$motionX(dart, 1.0D);
        dart.hit(target);
        assertEquals("arrow", target.last.getDamageType());
        assertSame(dart, target.last.getTrueSource(), "nobody shot it");
        Entity.mcc$set$motionX(dart, 1.0D);
        EntityArrow.mcc$set$shootingEntity(dart, shooter);
        dart.hit(target);
        assertEquals("arrow", target.last.getDamageType());
        assertTrue(target.last.isProjectile());
        assertSame(dart, target.last.getImmediateSource());
        assertSame(shooter, target.last.getTrueSource());
        var modern = target.last.mcc$modern(level);
        assertTrue(modern.is(DamageTypes.ARROW));
        assertSame(shooter.mcc$entity, modern.getEntity());
    }
}
