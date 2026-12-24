package org.kylebeep.legacyconnector.v1_12_2.entity;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathFinder;

/**
 * The modern navigations of 1.12.2 mobs. 1.12.2's {@code PathFinder.findPath} ends a search after 200 places, whatever the mob; the modern game allows 16 for
 * each block of the mob's follow range. Old tasks ask for a path to a place they may not reach at every third tick, and such a search always goes to its
 * end: a mob with a range of 28 looked at 448 places each time. A mob with a short range gave up earlier than it used to.
 */
final class Navigation1122 {
    /** The count in 1.12.2's {@code PathFinder.findPath(PathPoint, PathPoint, float)}; both games count the same way. */
    static final int PLACES = 200;

    private Navigation1122() {
    }

    static class Ground extends GroundPathNavigation {
        Ground(Mob mob, Level level) {
            super(mob, level);
        }

        @Override
        protected PathFinder createPathFinder(int places) {
            return super.createPathFinder(PLACES);
        }
    }

    static class Flying extends FlyingPathNavigation {
        Flying(Mob mob, Level level) {
            super(mob, level);
        }

        @Override
        protected PathFinder createPathFinder(int places) {
            return super.createPathFinder(PLACES);
        }
    }

    static class Water extends WaterBoundPathNavigation {
        Water(Mob mob, Level level) {
            super(mob, level);
        }

        @Override
        protected PathFinder createPathFinder(int places) {
            return super.createPathFinder(PLACES);
        }
    }
}
