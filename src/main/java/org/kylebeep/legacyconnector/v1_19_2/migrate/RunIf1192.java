package org.kylebeep.legacyconnector.v1_19_2.migrate;

import java.util.Map;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;

/** 1.19.2's RunIf: the task starts only while the predicate holds; with {@code checkWhileRunning} it stops once it no longer does.
 * A class of its own: mods name it (the task class a brain's task is replaced by). */
public class RunIf1192 implements BehaviorControl<LivingEntity> {
    private final Map<MemoryModuleType<?>, MemoryStatus> entryCondition;
    private final Predicate<LivingEntity> predicate;
    private final BehaviorControl<LivingEntity> task;
    private final boolean checkWhileRunning;

    /** The old constructors, for a mod's subclass ({@code new RunIf(..)} goes through {@link BrainTasks1192}, which also takes a factory's behaviour). */
    public RunIf1192(Map<MemoryModuleType<?>, MemoryStatus> entryCondition, Predicate<LivingEntity> predicate, Behavior<LivingEntity> task,
            boolean checkWhileRunning) {
        this(predicate, entryCondition, task, checkWhileRunning);
    }

    public RunIf1192(Predicate<LivingEntity> predicate, Behavior<LivingEntity> task, boolean checkWhileRunning) {
        this(predicate, Map.of(), task, checkWhileRunning);
    }

    public RunIf1192(Predicate<LivingEntity> predicate, Behavior<LivingEntity> task) {
        this(predicate, Map.of(), task, false);
    }

    public RunIf1192(Map<MemoryModuleType<?>, MemoryStatus> entryCondition, Behavior<LivingEntity> task) {
        this(entity -> true, entryCondition, task, false);
    }

    RunIf1192(Predicate<LivingEntity> predicate, Map<MemoryModuleType<?>, MemoryStatus> entryCondition, BehaviorControl<LivingEntity> task,
            boolean checkWhileRunning) {
        this.predicate = predicate;
        this.entryCondition = entryCondition;
        this.task = task;
        this.checkWhileRunning = checkWhileRunning;
    }

    @Override
    public Behavior.Status getStatus() {
        return task.getStatus();
    }

    @Override
    public boolean tryStart(ServerLevel level, LivingEntity entity, long gameTime) {
        for (Map.Entry<MemoryModuleType<?>, MemoryStatus> memory : entryCondition.entrySet()) {
            if (!entity.getBrain().checkMemory(memory.getKey(), memory.getValue())) return false;
        }
        return predicate.test(entity) && task.tryStart(level, entity, gameTime);
    }

    @Override
    public void tickOrStop(ServerLevel level, LivingEntity entity, long gameTime) {
        if (checkWhileRunning && !predicate.test(entity)) task.doStop(level, entity, gameTime);
        else task.tickOrStop(level, entity, gameTime);
    }

    @Override
    public void doStop(ServerLevel level, LivingEntity entity, long gameTime) {
        task.doStop(level, entity, gameTime);
    }

    @Override
    public String debugString() {
        return "RunIf: " + task.debugString();
    }
}
