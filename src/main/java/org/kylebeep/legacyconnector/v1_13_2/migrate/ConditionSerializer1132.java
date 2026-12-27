package org.kylebeep.legacyconnector.v1_13_2.migrate;

import com.google.gson.JsonObject;
import java.util.function.BooleanSupplier;

/** Forge 25's {@code IConditionSerializer}: from a recipe's condition object to a yes or no (Forge 28: an object with a name, read and written). */
@FunctionalInterface
public interface ConditionSerializer1132 {
    BooleanSupplier parse(JsonObject json);
}
