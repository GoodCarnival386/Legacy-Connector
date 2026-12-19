package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import com.google.common.collect.ImmutableSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.AcquirePoi;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.ValidateNearbyPoi;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 1.16-1.18 point of interest types used as objects (1.19 made them registry holders and dropped the type's predicate and the non-job
 * {@code UNEMPLOYED}/{@code NITWIT} types), for {@code forward/1.18.2/mc-calls.tsv} and {@code mc-fields.tsv} (blocks {@code r10-entity-ai}).
 * The predicates here accept a type and a holder of it alike, so a 1.18 predicate still works where 1.21.1 tests holders.
 */
public final class PoiTypes1182 {
    private PoiTypes1182() {
    }

    /**
     * {@code PoiType.UNEMPLOYED} / {@code NITWIT}: the job site of a profession without one. 1.19 has no such type; null is what a profession
     * with none answers ({@code LinkGaps1165.jobPoiType}) and what {@code Villagers1182.jobSite} reads as "no job site".
     */
    public static PoiType none() {
        return null;
    }

    /** The type a predicate argument names: a type, or a holder of one. */
    private static PoiType typeOf(Object value) {
        if (value instanceof PoiType type) return type;
        if (value instanceof Holder<?> holder && holder.value() instanceof PoiType type) return type;
        return null;
    }

    /** {@code type.getPredicate()}: this type (1.16-1.18 made each type's predicate "is this type"), as a type or a holder of it. */
    public static Predicate<Object> predicate(PoiType type) {
        return value -> type != null && typeOf(value) == type;
    }

    /** {@code PoiType.ALL}: every type. */
    public static Predicate<Object> all() {
        return value -> true;
    }

    /** {@code PoiType.ALL_STATES}: the block states of every registered type. */
    public static Set<BlockState> allStates() {
        ImmutableSet.Builder<BlockState> out = ImmutableSet.builder();
        for (PoiType type : BuiltInRegistries.POINT_OF_INTEREST_TYPE) out.addAll(type.matchingStates());
        return out.build();
    }

    /** {@code PoiType.forState(state)}: the type of the state, if any. */
    public static Optional<PoiType> forState(BlockState state) {
        return PoiTypes.forState(state).map(Holder::value);
    }

    /** {@code type.getBlockStates()}: its states. */
    public static ImmutableSet<BlockState> blockStates(PoiType type) {
        return ImmutableSet.copyOf(type.matchingStates());
    }

    /** {@code poiManager.existsAtPosition(type, pos)}: 1.19 takes the type's registry key. */
    public static boolean existsAtPosition(PoiManager manager, PoiType type, BlockPos pos) {
        return type != null && BuiltInRegistries.POINT_OF_INTEREST_TYPE.getResourceKey(type).map(key -> manager.existsAtPosition(key, pos)).orElse(false);
    }

    /** {@code record.getPoiType()}: the type, not its holder. */
    public static PoiType recordType(PoiRecord record) {
        return record.getPoiType().value();
    }

    /** The holder test 1.19's brain tasks take for a 1.18 type (none for null). */
    private static Predicate<Holder<PoiType>> holders(PoiType type) {
        return holder -> type != null && holder.value() == type;
    }

    /** {@code new AcquirePoi(type, memory, onlyIfAdult, event)}. */
    public static BehaviorControl<PathfinderMob> acquirePoi(PoiType type, MemoryModuleType<GlobalPos> memory, boolean onlyIfAdult, Optional<Byte> event) {
        return AcquirePoi.create(holders(type), memory, onlyIfAdult, event);
    }

    /** {@code new AcquirePoi(type, absentMemory, memory, onlyIfAdult, event)}. */
    public static BehaviorControl<PathfinderMob> acquirePoi(PoiType type, MemoryModuleType<GlobalPos> absentMemory, MemoryModuleType<GlobalPos> memory,
            boolean onlyIfAdult, Optional<Byte> event) {
        return AcquirePoi.create(holders(type), absentMemory, memory, onlyIfAdult, event);
    }

    /** {@code new ValidateNearbyPoi(type, memory)}. */
    public static BehaviorControl<LivingEntity> validateNearbyPoi(PoiType type, MemoryModuleType<GlobalPos> memory) {
        return ValidateNearbyPoi.create(holders(type), memory);
    }
}
