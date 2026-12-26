package org.kylebeep.legacyconnector.core.data;

import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Data components that carry legacy state no modern component expresses. */
public final class CompatComponents {
    public static final DeferredRegister<DataComponentType<?>> REGISTER = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, "legacyconnector");

    /**
     * Legacy item metadata for subtypes that were not flattened into their own modern item (for example values a
     * mod only creates at runtime). Persisted and synced, so such stacks survive saving and network transfer.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> LEGACY_META = REGISTER.register("legacy_meta",
            () -> DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    /**
     * Forge's {@code ForgeCaps} tag of an item stack: the saved data of the legacy capability providers of the stack (the item's
     * {@code initCapabilities} provider under {@code Parent}, attached providers under their ids). Forge kept it beside the stack's tag and carried
     * it through copies and saves; here it is persisted and synced like any component (written back by {@code Caps1201.writeBack}).
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.nbt.CompoundTag>> FORGE_CAPS = REGISTER.register("forge_caps",
            () -> DataComponentType.<net.minecraft.nbt.CompoundTag>builder().persistent(net.minecraft.nbt.CompoundTag.CODEC)
                    .networkSynchronized(ByteBufCodecs.COMPOUND_TAG).build());

    /**
     * The same of a stack's Forge 1.12.2 providers. A component of its own: both kinds of mods may attach something to the same stack. Forge 1.12.2 saved
     * and copied this data and never sent it, so it is taken out of what goes to the other side ({@code LegacyStackData.withoutCaps}).
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.nbt.CompoundTag>> FORGE_CAPS_1122 = REGISTER.register("forge_caps_1122",
            () -> DataComponentType.<net.minecraft.nbt.CompoundTag>builder().persistent(net.minecraft.nbt.CompoundTag.CODEC).build());

    /** How an old mod's trade compares its price; part of the price only, never of a stack ({@code OldTradeCosts}). */
    // the type itself, not its registry entry: Fabric mods make their trades in the entry point, before anything is registered
    public static final DataComponentType<Integer> TRADE_RULE =
            DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build();

    static {
        REGISTER.register("trade_rule", () -> TRADE_RULE);
    }

    private CompatComponents() {}

    public static DataComponentType<Integer> legacyMeta() {
        return LEGACY_META.get();
    }
}
