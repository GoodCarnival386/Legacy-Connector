package org.kylepitcock.legacyconnector.core.data;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Properties of legacy enchantments that 1.21.1's enchantment data has no field for, kept as effect components of the generated entry (synced with it). */
public final class CompatEnchantments {
    public static final DeferredRegister<DataComponentType<?>> REGISTER = DeferredRegister.create(Registries.ENCHANTMENT_EFFECT_COMPONENT_TYPE, "legacyconnector");

    /**
     * The lowest level ({@code Enchantment.getMinLevel}), which every version up to 1.20.6 let an enchantment choose; 1.21.1 always answers 1. The
     * enchanting table, loot, villagers' books and the creative tabs still ask the method, so they follow it. Written only when it is above 1.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> MIN_LEVEL = REGISTER.register("min_level",
            () -> DataComponentType.<Integer>builder().persistent(ExtraCodecs.POSITIVE_INT).build());

    private CompatEnchantments() {}

    /** Adds the lowest level to a generated enchantment file. */
    public static void writeMinLevel(JsonObject enchantment, int min, int max) {
        int level = Math.min(min, max);
        if (level <= 1) return;
        JsonObject effects = enchantment.getAsJsonObject("effects");
        if (effects == null) enchantment.add("effects", effects = new JsonObject());
        effects.addProperty("legacyconnector:min_level", level);
    }

    /** The lowest level of an enchantment; {@code original} for one that does not state it. */
    public static int minLevel(Enchantment enchantment, int original) {
        if (!MIN_LEVEL.isBound()) return original;
        Integer level = enchantment.effects().get(MIN_LEVEL.get());
        return level == null ? original : level;
    }
}
