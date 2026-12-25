package org.kylebeep.legacyconnector.v1_19_2.migrate;

import com.google.common.collect.ImmutableMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.Behavior;

/** 1.16-1.19.2's {@code DoNothing} for a mod's subclass: a behavior that runs for its duration (1.19.3 made it a bare {@code BehaviorControl}). */
public class LegacyDoNothing1192 extends Behavior<LivingEntity> {
    public LegacyDoNothing1192(int min, int max) {
        super(ImmutableMap.of(), min, max);
    }

    @Override
    protected boolean canStillUse(ServerLevel level, LivingEntity entity, long gameTime) {
        return true;
    }
}
