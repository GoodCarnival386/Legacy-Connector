package org.kylebeep.legacyconnector.core;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * Numbers of the old games' mob classes that 1.21.1 changed, for the hosts of old mobs only (the comparison, version by version, is
 * {@code tools/dev/mob-rules-audit.tsv}).
 */
public final class LegacyMobRules {
    private LegacyMobRules() {}

    /**
     * What a place costs a mob on its way. No old game knew a place beside water; up to 1.8.9 water was as good as ground unless the mod had the mob
     * avoid it, and a swimmer already in the water could always go on.
     */
    public static float pathCost(PathType type, float cost, boolean freeWater, boolean swims) {
        if (type == PathType.WATER_BORDER) return cost == type.getMalus() ? 0.0F : cost;
        if (type != PathType.WATER || !freeWater) return cost;
        return cost == type.getMalus() || cost < 0.0F && swims ? 0.0F : cost;
    }

    /**
     * {@code Entity.applyEntityCollision}: two that touch move apart, whatever they are (1.21.1 asks both whether they can be pushed, which a mod's plain
     * entity cannot). The pushed one's {@code entityCollisionReduction} takes its share from both pushes (1: neither moves). Since 1.9 one that carries
     * somebody stays where it is, and nothing happens between riders of one mount or with one that passes through blocks.
     */
    public static void collide(Entity pushed, Entity other, float reduction, boolean since19) {
        if (since19 ? pushed.isPassengerOfSameVehicle(other) || pushed.noPhysics || other.noPhysics
                : pushed.getVehicle() == other || other.getVehicle() == pushed || other.isSpectator()) return;
        double x = other.getX() - pushed.getX();
        double z = other.getZ() - pushed.getZ();
        double far = Math.max(Math.abs(x), Math.abs(z));
        if (far < 0.009999999776482582D) return;
        far = (float) Math.sqrt(far);
        double share = Math.min(1.0D, 1.0D / far) / far * 0.05000000074505806D * (1.0F - reduction);
        if (!since19 || !pushed.isVehicle()) pushed.push(-x * share, 0.0D, -z * share);
        if (!since19 || !other.isVehicle()) other.push(x * share, 0.0D, z * share);
    }

    /** Damage left after armour up to 1.8.9: each point takes a twenty-fifth, however hard the blow. */
    public static float afterArmour(float damage, int points) {
        return damage * (25 - Math.min(25, Math.max(0, points))) / 25.0F;
    }

    /** How far a walking mob turns towards its way in a tick: 30 degrees up to 1.8.9 ({@code EntityMoveHelper}, Beta's {@code tickLiving}), 90 since. */
    public static float walkingTurn(float most) {
        return Math.min(30.0F, most);
    }

    /** What a mob paddles with in water: up to 1.7.10 one with the new AI had twice the push. */
    public static float paddle(float amount, boolean newAi) {
        return newAi ? amount * 2.0F : amount;
    }
}
