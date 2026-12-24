package org.kylebeep.legacyconnector.core.data;

import com.mojang.serialization.Codec;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * The mod's data components for unit tests. The mod registers them at load, which a unit test never reaches, so a test
 * binds one stand-in per component here. The binding is shared by every test of the JVM and never undone: a stack made in
 * one test keeps the same component type in the next, and a test passes alone, in a subset and in any order.
 */
public final class TestComponents {
    private static final DataComponentType<Integer> LEGACY_META_STAND_IN =
            DataComponentType.<Integer>builder().persistent(Codec.INT).build();

    private TestComponents() {}

    private static final DataComponentType<net.minecraft.nbt.CompoundTag> FORGE_CAPS_STAND_IN =
            DataComponentType.<net.minecraft.nbt.CompoundTag>builder().persistent(net.minecraft.nbt.CompoundTag.CODEC).build();

    /** Binds {@link CompatComponents#LEGACY_META} unless something bound it already. */
    public static synchronized void bindLegacyMeta() {
        bind(CompatComponents.LEGACY_META, LEGACY_META_STAND_IN);
    }

    /** Binds {@link CompatComponents#FORGE_CAPS} unless something bound it already. */
    public static synchronized void bindForgeCaps() {
        bind(CompatComponents.FORGE_CAPS, FORGE_CAPS_STAND_IN);
    }

    private static void bind(DeferredHolder<?, ?> component, DataComponentType<?> standIn) {
        if (component.isBound()) return;
        try {
            var field = DeferredHolder.class.getDeclaredField("holder");
            field.setAccessible(true);
            field.set(component, Holder.direct(standIn));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("cannot bind a component for tests", e);
        }
    }
}
