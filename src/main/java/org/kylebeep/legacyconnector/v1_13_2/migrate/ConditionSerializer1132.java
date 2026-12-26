package org.kylebeep.legacyconnector.v1_13_2.migrate;

import com.google.gson.JsonObject;
import java.util.function.BooleanSupplier;

/** Forge 25's {@code IConditionSerializer}: a recipe condition was a function from its JSON object to a yes or no ({@link Conditions1132}). */
@FunctionalInterface
public interface ConditionSerializer1132 {
    BooleanSupplier parse(JsonObject json);
}
