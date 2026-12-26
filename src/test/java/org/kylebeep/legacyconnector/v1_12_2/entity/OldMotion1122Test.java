package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.Monsters1122;

/** How a hosted mob moves and is moved, by the numbers in 1.12.2's bytecode ({@code tools/dev/mob-rules-audit.tsv}). */
class OldMotion1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @Test
    void theModsSpeedInTheAirReachesTheGame() throws ReflectiveOperationException {
        var mob = HostedMob1122.of(Monsters1122.Plain.class);
        assertEquals(0.02F, HostedMob1122.host(mob).getFlyingSpeed());
        EntityLivingBase.mcc$set$jumpMovementFactor(mob, 0.1F);
        assertEquals(0.1F, HostedMob1122.host(mob).getFlyingSpeed());
    }

    @Test
    void theShoreCostsNothingAndWaterItsPrice() throws ReflectiveOperationException {
        var host = HostedMob1122.host(HostedMob1122.of(Monsters1122.Plain.class));
        assertEquals(0.0F, host.getPathfindingMalus(PathType.WATER_BORDER));
        assertEquals(8.0F, host.getPathfindingMalus(PathType.WATER));
    }

    @Test
    void itBreathesInAtOnce() throws ReflectiveOperationException {
        assertEquals(300, HostedMob1122.host(HostedMob1122.of(Monsters1122.Plain.class)).increaseAirSupply(-10));
    }

    @Test
    void aRiderSitsThreeQuartersUp() throws ReflectiveOperationException {
        var mount = HostedMob1122.of(Monsters1122.Plain.class);
        var rider = HostedMob1122.host(HostedMob1122.of(Monsters1122.Plain.class));
        HostedMob1122.host(mount).positionRider(rider, net.minecraft.world.entity.Entity::setPos);
        assertEquals(mount.getMountedYOffset(), rider.getY(), 1.0E-6D);
        assertEquals(EntityLivingBase.mcc$get$height(mount) * 0.75D, rider.getY(), 1.0E-6D);
    }

    @Test
    void aBlowPushesInFullOrNotAtAll() throws ReflectiveOperationException {
        var host = HostedMob1122.host(HostedMob1122.of(Monsters1122.Plain.class));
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
