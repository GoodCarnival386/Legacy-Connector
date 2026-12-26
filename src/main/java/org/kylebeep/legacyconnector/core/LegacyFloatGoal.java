package org.kylebeep.legacyconnector.core;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.neoforged.neoforge.common.NeoForgeMod;

/**
 * The swimming task of old mobs ({@code EntityAISwimming}): it ran as long as the mob was in the water as the old game saw it ({@link LegacySwim#wet}). The
 * modern goal ends where the water is 0.4 deep, so a mob hovered there instead of bobbing up to where it dropped back.
 */
public final class LegacyFloatGoal extends FloatGoal {
    private final Mob mob;

    public LegacyFloatGoal(Mob mob) {
        super(mob);
        this.mob = mob;
    }

    @Override
    public boolean canUse() {
        if (!mob.isInWater()) return super.canUse();
        return LegacySwim.wet(mob.getY(), mob.getFluidTypeHeight(NeoForgeMod.WATER_TYPE.value())) || mob.isInLava();
    }
}
