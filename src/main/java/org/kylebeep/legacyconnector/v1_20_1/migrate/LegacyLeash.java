package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.Mob;

/**
 * 1.20.1's two halves of a mob's leash tick, put back for mods' hooks: {@code Mob.tickLeash()} (a saved lead is restored, one whose end died drops) and
 * {@code PathfinderMob.tickLeash()}, which called the first and then pulled the mob. 1.21.1 does both in {@code Leashable.tickLeash(entity)}, which still
 * does all the work here; mixins put the empty shapes of the old methods into the two classes.
 */
public final class LegacyLeash {
    /** Implemented by every mob: 1.20.1's {@code Mob.tickLeash()}. */
    public interface Ends {
        void lc$leashEnds();
    }

    /** Implemented by every pathfinder mob: 1.20.1's {@code PathfinderMob.tickLeash()}. */
    public interface Pull {
        void lc$leashPull();
    }

    private LegacyLeash() {}

    /** One leash tick through the old methods; a mob without a lead has nothing to do in either half, hooks run all the same. */
    public static void tick(Mob mob) {
        if (mob instanceof Pull path) {
            path.lc$leashPull();
            return;
        }
        ((Ends) mob).lc$leashEnds();
        pull(mob);
    }

    /** The first half: 1.21.1's tick, when it would restore or drop the lead. */
    public static void ends(Mob mob) {
        Leashable.LeashData data = mob.getLeashData();
        if (data == null) return;
        boolean broken = data.leashHolder != null && (!mob.isAlive() || !data.leashHolder.isAlive());
        if (broken || data.delayedLeashInfo != null) Leashable.tickLeash(mob);
    }

    /** The second half: 1.21.1's tick of a mob that is held. */
    public static void pull(Mob mob) {
        Leashable.LeashData data = mob.getLeashData();
        if (data != null && data.leashHolder != null) Leashable.tickLeash(mob);
    }
}
