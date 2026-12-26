package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.MobRules1710;

/** How a hosted mob moves and is moved, by the numbers in 1.7.10's bytecode ({@code tools/dev/mob-rules-audit.tsv}). */
class OldMotion1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
    }

    @Test
    void theModsSpeedInTheAirReachesTheGame() throws ReflectiveOperationException {
        var mob = HostedMob1710.of(MobRules1710.Traveller.class);
        assertEquals(0.02F, HostedMob1710.host(mob).getFlyingSpeed());
        EntityLivingBase.mcc$set$jumpMovementFactor(mob, 0.1F);
        assertEquals(0.1F, HostedMob1710.host(mob).getFlyingSpeed());
    }

    @Test
    void theShoreAndTheWaterCostNothing() throws ReflectiveOperationException {
        var host = HostedMob1710.host(HostedMob1710.of(MobRules1710.Traveller.class));
        assertEquals(0.0F, host.getPathfindingMalus(PathType.WATER_BORDER));
        assertEquals(0.0F, host.getPathfindingMalus(PathType.WATER));
        host.setPathfindingMalus(PathType.WATER, -1.0F);
        assertEquals(-1.0F, host.getPathfindingMalus(PathType.WATER), "setAvoidsWater, on land");
    }

    @Test
    void itBreathesInAtOnce() throws ReflectiveOperationException {
        assertEquals(300, HostedMob1710.host(HostedMob1710.of(MobRules1710.Traveller.class)).increaseAirSupply(-10));
    }

    @Test
    void aMobThatCannotBeShovedShovesNobody() throws ReflectiveOperationException {
        var heavy = HostedMob1710.of(MobRules1710.Traveller.class);
        var other = HostedMob1710.host(HostedMob1710.of(MobRules1710.Traveller.class));
        other.setPos(0.5D, 0.0D, 0.0D);
        HostedMob1710.host(heavy).push(other);
        assertTrue(other.getDeltaMovement().x > 0.0D);
        other.setDeltaMovement(Vec3.ZERO);
        HostedMob1710.host(heavy).setDeltaMovement(Vec3.ZERO);
        heavy.entityCollisionReduction = 1.0F;
        HostedMob1710.host(heavy).push(other);
        assertEquals(Vec3.ZERO, other.getDeltaMovement());
        assertEquals(Vec3.ZERO, HostedMob1710.host(heavy).getDeltaMovement());
    }

    @Test
    void aRiderSitsThreeQuartersUp() throws ReflectiveOperationException {
        var mount = HostedMob1710.of(MobRules1710.Traveller.class);
        var rider = HostedMob1710.host(HostedMob1710.of(MobRules1710.Traveller.class));
        org.kylebeep.legacyconnector.Allocated.set(HostedMob1710.host(mount), net.minecraft.world.entity.Entity.class, "passengers",
                com.google.common.collect.ImmutableList.of(rider));
        HostedMob1710.host(mount).positionRider(rider, net.minecraft.world.entity.Entity::setPos);
        assertEquals(mount.getMountedYOffset(), rider.getY(), 1.0E-6D);
        assertEquals(EntityLivingBase.mcc$get$height(mount) * 0.75D, rider.getY(), 1.0E-6D);
    }

    @Test
    void aBlowPushesInFullOrNotAtAll() throws ReflectiveOperationException {
        var host = HostedMob1710.host(HostedMob1710.of(MobRules1710.Traveller.class));
        host.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.5D);
        int pushed = 0;
        for (int i = 0; i < 200; i++) {
            host.setDeltaMovement(Vec3.ZERO);
            host.mcc$knockBack(0.4D, 1.0D, 0.0D);
            double x = host.getDeltaMovement().x;
            if (x != 0.0D) {
                assertEquals(-0.4D, x, 1.0E-6D);
                pushed++;
            }
        }
        assertTrue(pushed > 50 && pushed < 150, "about half of them: " + pushed);
    }
}
