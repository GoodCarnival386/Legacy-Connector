package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;

/**
 * Stands in for {@code SimpleCriterionTrigger} (1.20.1) as the base of a mod's custom advancement trigger: the mod writes {@code createInstance(JsonObject,
 * ContextAwarePredicate, DeserializationContext)} and {@code serializeToJson}, 1.21.1 wants a {@code Codec}. The codec here reads the conditions as JSON, finds the
 * {@code player} predicate, and hands both to the mod's method.
 */
@SuppressWarnings({"unchecked", "rawtypes"})
public abstract class LegacySimpleCriterionTrigger<T extends LegacyCriterionInstance> extends SimpleCriterionTrigger<T> {
    private Codec<T> codec;

    /** 1.20.1 triggers name themselves; a 20.2 trigger has no id of its own, it is the one it was registered under. */
    public ResourceLocation getId() {
        return net.minecraft.core.registries.BuiltInRegistries.TRIGGER_TYPES.getKey(this);
    }

    /** What a 1.20.1 trigger overrides. */
    protected T createInstance(JsonObject json, ContextAwarePredicate player, LegacyDeserializationContext context) {
        return createInstance(json, java.util.Optional.ofNullable(player), context);
    }

    /** What a 20.2 trigger overrides: the same with the player predicate as an Optional. */
    protected T createInstance(JsonObject json, java.util.Optional<ContextAwarePredicate> player, LegacyDeserializationContext context) {
        throw new UnsupportedOperationException(getClass().getName() + " overrides no createInstance");
    }

    /** {@code createInstance(json, context)}: the 1.20.1 entry point that reads the {@code player} predicate and calls the mod's three-argument method. */
    public final T createInstance(JsonObject json, LegacyDeserializationContext context) {
        return createInstance(json, CritCompat.entityFromJson(json, "player", context), context);
    }

    @Override
    public final Codec<T> codec() {
        if (codec == null) codec = new Codec<T>() {
            @Override
            public <U> DataResult<Pair<T, U>> decode(DynamicOps<U> ops, U input) {
                DynamicOps<?> before = CritCompat.CURRENT.get();
                CritCompat.CURRENT.set(ops);
                try {
                    JsonObject json = CritCompat.asObject(ops.convertTo(JsonOps.INSTANCE, input));
                    T instance = createInstance(json, new LegacyDeserializationContext(getId()));
                    return DataResult.success(Pair.of(instance, ops.empty()));
                } catch (RuntimeException e) {
                    return DataResult.error(() -> "Cannot read the conditions of trigger " + getId() + ": " + e);
                } finally {
                    CritCompat.CURRENT.set(before);
                    if (before == null) CritCompat.CURRENT.remove();
                }
            }

            @Override
            public <U> DataResult<U> encode(T instance, DynamicOps<U> ops, U prefix) {
                try {
                    JsonObject json = instance.serializeToJson(LegacySerializationContext.INSTANCE);
                    U converted = JsonOps.INSTANCE.convertTo(ops, (JsonElement) json);
                    return DataResult.success(converted);
                } catch (RuntimeException e) {
                    return DataResult.error(() -> "Cannot write the conditions of trigger " + getId() + ": " + e);
                }
            }
        };
        return codec;
    }
}
