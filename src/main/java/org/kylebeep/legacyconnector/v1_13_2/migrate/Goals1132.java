package org.kylebeep.legacyconnector.v1_13_2.migrate;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.pathfinder.Path;

/** Tasks and paths of 1.13.2's mobs (forward stage Y0). */
public final class Goals1132 {
    private static final int MOVE = 1, LOOK = 2, JUMP = 4;

    private Goals1132() {}

    /**
     * {@code task.setMutexBits(bits)}: two tasks with a common bit never ran together. 1.14 names what the bits stood for; read from the game's own tasks
     * in both versions: 1 moves (wander, panic), 2 looks (watch closest), 4 jumps (swim), and 1 on a target task, which had a list of its own, is the target.
     * Bits a mod made up have no flag and are left out.
     */
    public static void setMutexBits(Goal task, int bits) {
        EnumSet<Goal.Flag> flags = EnumSet.noneOf(Goal.Flag.class);
        if (task instanceof TargetGoal) {
            if (bits != 0) flags.add(Goal.Flag.TARGET);
        } else {
            if ((bits & MOVE) != 0) flags.add(Goal.Flag.MOVE);
            if ((bits & LOOK) != 0) flags.add(Goal.Flag.LOOK);
            if ((bits & JUMP) != 0) flags.add(Goal.Flag.JUMP);
        }
        task.setFlags(flags);
    }

    /** {@code task.getMutexBits()}. */
    public static int getMutexBits(Goal task) {
        EnumSet<Goal.Flag> flags = task.getFlags();
        int bits = 0;
        if (flags.contains(Goal.Flag.MOVE) || flags.contains(Goal.Flag.TARGET)) bits |= MOVE;
        if (flags.contains(Goal.Flag.LOOK)) bits |= LOOK;
        if (flags.contains(Goal.Flag.JUMP)) bits |= JUMP;
        return bits;
    }

    /** {@code getPathToPos}: the search ended on the block itself, which is a distance of 0 since 1.14. */
    public static Path createPath(PathNavigation navigation, BlockPos to) {
        return navigation.createPath(to, 0);
    }

    /** {@code getPathToXYZ}. */
    public static Path createPath(PathNavigation navigation, double x, double y, double z) {
        return navigation.createPath(x, y, z, 0);
    }

    /** {@code getPathToEntityLiving}. */
    public static Path createPath(PathNavigation navigation, Entity to) {
        return navigation.createPath(to, 0);
    }
}
