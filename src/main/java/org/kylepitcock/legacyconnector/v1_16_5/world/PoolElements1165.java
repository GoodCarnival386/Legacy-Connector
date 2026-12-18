package org.kylepitcock.legacyconnector.v1_16_5.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;

/**
 * Forward stage A1: 1.16's single pool elements took their processor list as a {@code Supplier} (1.18: a holder). A mod's own element class (a subclass
 * whose constructor still takes the supplier, read by its codec through {@code processorsCodec()}) gets the supplier form from
 * {@link #processorsCodec()}, and its super call hands the holder on ({@link #holder}); a supplier this class made gives back the holder it wraps, so data
 * that named a processor list by id is written back by id.
 */
public final class PoolElements1165 {
    private PoolElements1165() {}

    /** A 1.16 processor-list supplier over a 1.18+ holder. */
    public record ProcessorSupplier(Holder<StructureProcessorList> holder) implements Supplier<StructureProcessorList> {
        @Override
        public StructureProcessorList get() {
            return holder.value();
        }
    }

    /** 1.16's {@code StructurePoolElement.processorsCodec()}: the {@code processors} field as a supplier. */
    public static <E extends StructurePoolElement> RecordCodecBuilder<E, Supplier<StructureProcessorList>> processorsCodec() {
        return StructureProcessorType.LIST_CODEC.<Supplier<StructureProcessorList>>xmap(ProcessorSupplier::new, PoolElements1165::holder)
                .fieldOf("processors")
                .forGetter(e -> e instanceof SinglePoolElement single ? new ProcessorSupplier(single.processors) : new ProcessorSupplier(empty()));
    }

    /** The holder a 1.16 processor-list supplier stands for (one made here gives its own; any other is a direct holder of its value). */
    public static Holder<StructureProcessorList> holder(Supplier<?> supplier) {
        if (supplier instanceof ProcessorSupplier s) return s.holder();
        if (supplier != null && supplier.get() instanceof StructureProcessorList list) return Holder.direct(list);
        return empty();
    }

    /** 1.16-1.20's {@code StructurePoolElementType.register(id, Codec)}: the type of a mod's pool element (1.20.5 types hold a map codec). */
    @SuppressWarnings("unchecked")
    public static <P extends StructurePoolElement> StructurePoolElementType<P> registerType(String id, Codec<P> codec) {
        MapCodec<P> map = MapCodec.assumeMapUnsafe(codec);
        StructurePoolElementType<P> type = () -> map;
        return (StructurePoolElementType<P>) org.kylepitcock.legacyconnector.v1_20_1.migrate.MiscCompat.registerLate(
                (net.minecraft.core.Registry) BuiltInRegistries.STRUCTURE_POOL_ELEMENT, ResourceLocation.parse(id), type);
    }

    private static Holder<StructureProcessorList> empty() {
        return Holder.direct(new StructureProcessorList(List.of()));
    }
}
