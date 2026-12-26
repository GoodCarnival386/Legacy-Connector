package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.Walkers1710;

/** A mob is moved once a tick, whoever runs its move helper: the game after the AI, the mod's AI, or a helper class of the mod's own. */
class MoveHelper1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static <T extends Walkers1710.Walker> T mob(Class<T> type) throws ReflectiveOperationException {
        T mob = HostedMob1710.in(type, BlocksLevel.of(Map.of()).withWorldData().withDamage());
        mob.setLocationAndAngles(0.5, 64.0, 0.5, 0.0F, 0.0F);
        return mob;
    }

    /** The mob's part of a tick: its AI, then the controls the game runs after it. */
    private static float tick(Walkers1710.Walker mob) {
        var host = HostedMob1710.host(mob);
        host.customServerAiStep();
        host.getMoveControl().tick();
        return host.zza;
    }

    private static float speed(Entity mob) {
        return (float) HostedMob1710.host(mob).getAttributeValue(Attributes.MOVEMENT_SPEED);
    }

    @Test
    void theGameMovesItAfterTheAi() throws ReflectiveOperationException {
        var mob = mob(Walkers1710.Walker.class);
        mob.getMoveHelper().setMoveTo(0.5, 64.0, 9.5, 1.0D);
        assertTrue(mob.getMoveHelper().isUpdating());
        assertEquals(speed(mob), tick(mob), 1.0E-6F);
        assertEquals(0.0F, tick(mob), "nothing asks it to go on");
    }

    @Test
    void whatTheModsAiMovedIsNotMovedAgain() throws ReflectiveOperationException {
        var mob = mob(Walkers1710.Driver.class);
        mob.getMoveHelper().setMoveTo(0.5, 64.0, 9.5, 1.0D);
        // a second run, which has nothing to do, would stop it in the same tick
        assertEquals(speed(mob), tick(mob), 1.0E-6F);
        assertEquals(1, mob.runs);
        assertEquals(0.0F, tick(mob));
    }

    @Test
    void aHelperOfTheModsOwnTurnsAndWalksAsTheOldOne() throws ReflectiveOperationException {
        var mob = mob(Walkers1710.WithOwnHelper.class);
        // straight behind it: half a turn, of which one tick allows thirty degrees
        mob.getMoveHelper().setMoveTo(0.5, 64.0, -8.5, 1.0D);
        assertEquals(speed(mob), tick(mob), 1.0E-6F);
        assertEquals(1, mob.runs);
        assertEquals(30.0F, Math.abs(HostedMob1710.host(mob).getYRot()), 1.0E-3F);
        assertEquals(0.0F, tick(mob), "the move was used up");
        assertEquals(2, mob.runs);
        assertEquals(30.0F, Math.abs(HostedMob1710.host(mob).getYRot()), 1.0E-3F);
    }
}
