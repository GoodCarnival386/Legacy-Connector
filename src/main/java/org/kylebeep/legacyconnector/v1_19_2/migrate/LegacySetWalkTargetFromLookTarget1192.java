package org.kylebeep.legacyconnector.v1_19_2.migrate;

import java.util.function.Function;
import java.util.function.Predicate;
import com.google.common.collect.ImmutableMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.PositionTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;

/** 1.16-1.19.2's {@code SetWalkTargetFromLookTarget} behavior for a mod's subclass: 1.19.3 made it a factory. */
public class LegacySetWalkTargetFromLookTarget1192 extends Behavior<LivingEntity> {
    private final Predicate<LivingEntity> canSetWalkTarget;
    private final Function<LivingEntity, Float> speedModifier;
    private final int closeEnoughDistance;

    public LegacySetWalkTargetFromLookTarget1192(float speed, int closeEnough) {
        this(entity -> true, entity -> speed, closeEnough);
    }

    public LegacySetWalkTargetFromLookTarget1192(Predicate<LivingEntity> predicate, Function<LivingEntity, Float> speed, int closeEnough) {
        super(ImmutableMap.of(MemoryModuleType.WALK_TARGET, MemoryStatus.VALUE_ABSENT, MemoryModuleType.LOOK_TARGET, MemoryStatus.VALUE_PRESENT));
        this.canSetWalkTarget = predicate;
        this.speedModifier = speed;
        this.closeEnoughDistance = closeEnough;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, LivingEntity entity) {
        return canSetWalkTarget.test(entity);
    }

    @Override
    protected void start(ServerLevel level, LivingEntity entity, long gameTime) {
        PositionTracker look = entity.getBrain().getMemory(MemoryModuleType.LOOK_TARGET).orElse(null);
        if (look != null) entity.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(look, speedModifier.apply(entity), closeEnoughDistance));
    }
}
