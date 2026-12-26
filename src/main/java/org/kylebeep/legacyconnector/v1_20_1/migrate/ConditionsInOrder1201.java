package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import net.minecraft.util.ExtraCodecs;
import net.neoforged.neoforge.common.conditions.ICondition;

/**
 * The conditions of a 1.20.1 data file, read one after the other: Forge stopped at the first that did not hold, so a file for another mod asks
 * {@code mod_loaded} first and that mod's own condition type after it. NeoForge reads the whole list before it tests any, and fails the file (an error with
 * a stack trace in the log for each) when that mod, and so its condition type, is absent. The data converter puts such lists into this one condition.
 */
public record ConditionsInOrder1201(JsonElement conditions) implements ICondition {
    /** Its id, written by the loader's {@code DataConverter1201}. */
    public static final String ID = "legacyconnector:in_order";
    public static final MapCodec<ConditionsInOrder1201> CODEC = ExtraCodecs.JSON.fieldOf("conditions").xmap(ConditionsInOrder1201::new, ConditionsInOrder1201::conditions);

    @Override
    public boolean test(IContext context) {
        return holds(conditions, context);
    }

    /** Whether all hold, reading none behind the first that does not. One that is reached and cannot be read fails the file, as it did. */
    public static boolean holds(JsonElement conditions, IContext context) {
        if (!(conditions instanceof JsonArray list)) throw new JsonParseException("The conditions are no list: " + conditions);
        for (JsonElement e : list) {
            if (!ICondition.CODEC.parse(JsonOps.INSTANCE, e).getOrThrow(JsonParseException::new).test(context)) return false;
        }
        return true;
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }
}
