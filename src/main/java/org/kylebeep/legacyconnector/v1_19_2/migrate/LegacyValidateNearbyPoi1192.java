package org.kylebeep.legacyconnector.v1_19_2.migrate;

import java.util.function.Predicate;
import com.google.common.collect.ImmutableMap;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.ValidateNearbyPoi;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.village.poi.PoiType;

/** 1.16-1.19.2's {@code ValidateNearbyPoi} behavior for a mod's subclass: 1.19.3 made it a factory, which this one starts. */
public class LegacyValidateNearbyPoi1192 extends Behavior<LivingEntity> {
    private final MemoryModuleType<GlobalPos> memory;
    private final BehaviorControl<LivingEntity> validate;

    /** 1.16-1.18.1: the point of interest type itself. */
    public LegacyValidateNearbyPoi1192(PoiType type, MemoryModuleType<GlobalPos> memory) {
        this(holder -> holder.value() == type, memory);
    }

    public LegacyValidateNearbyPoi1192(Predicate<Holder<PoiType>> types, MemoryModuleType<GlobalPos> memory) {
        super(ImmutableMap.of(memory, MemoryStatus.VALUE_PRESENT));
        this.memory = memory;
        this.validate = ValidateNearbyPoi.create(types, memory);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, LivingEntity entity) {
        GlobalPos at = entity.getBrain().getMemory(memory).orElse(null);
        return at != null && level.dimension() == at.dimension() && at.pos().closerToCenterThan(entity.position(), 16.0D);
    }

    @Override
    protected void start(ServerLevel level, LivingEntity entity, long gameTime) {
        validate.tryStart(level, entity, gameTime);
    }
}
