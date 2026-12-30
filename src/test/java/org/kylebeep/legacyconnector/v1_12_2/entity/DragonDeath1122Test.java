package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.entity.boss.EntityDragon;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.WorldProviderEnd;
import legacyconnector.v1_12_2.net.minecraft.world.end.DragonFightManager;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.Dragons1122;

/** A 1.12.2 mod's dragon dies as the game's class did: 200 ticks of rising, explosions and experience (500, or 12000 in an End never cleared). */
class DragonDeath1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
    }

    private static Dragons1122.Dragon dragon() throws ReflectiveOperationException {
        var dragon = HostedMob1122.of(Dragons1122.Dragon.class);
        dragon.land = Allocated.of(Dragons1122.Land.class).reset();
        return dragon;
    }

    private static void die(Dragons1122.Dragon dragon, int ticks) {
        for (int i = 0; i < ticks; i++) HostedMob1122.host(dragon).tickDeath();
    }

    private static long count(Dragons1122.Dragon dragon, String what) {
        return dragon.land.log.stream().filter(what::equals).count();
    }

    @Test
    void aModsDragonDiesAsTheGamesDid() throws ReflectiveOperationException {
        var dragon = dragon();
        die(dragon, 199);
        assertEquals(199, EntityDragon.mcc$get$deathTicks(dragon));
        assertEquals(0, dragon.gone);
        die(dragon, 1);
        assertEquals(1, dragon.gone);
        assertEquals(500, dragon.land.experience);
        assertEquals(20.0, dragon.risen, 1.0E-4);
        assertEquals(1, count(dragon, "broadcast 1028"));
        assertEquals(200, count(dragon, "EXPLOSION_LARGE"));
        assertEquals(21, count(dragon, "EXPLOSION_HUGE"));
        assertTrue(dragon.mcc$entity.noPhysics && dragon.mcc$entity.isNoGravity());
    }

    @Test
    void theClientOnlyShowsIt() throws ReflectiveOperationException {
        var dragon = dragon();
        Allocated.set(dragon.land, World.class, "isRemote", true);
        die(dragon, 200);
        assertEquals(200, EntityDragon.mcc$get$deathTicks(dragon));
        assertEquals(0, dragon.gone);
        assertEquals(0, dragon.land.experience);
        assertEquals(0, count(dragon, "broadcast 1028"));
        assertEquals(21, count(dragon, "EXPLOSION_HUGE"));
    }

    @Test
    void anEndWhoseDragonWasNeverKilledGivesMore() throws ReflectiveOperationException {
        var fight = new DragonFightManager(Allocated.of(EndDragonFight.class));
        var dragon = dragon();
        World.mcc$set$provider(dragon.land, new WorldProviderEnd() {
            @Override
            public DragonFightManager getDragonFightManager() {
                return fight;
            }
        });
        die(dragon, 200);
        assertEquals(12000, dragon.land.experience);
    }
}
