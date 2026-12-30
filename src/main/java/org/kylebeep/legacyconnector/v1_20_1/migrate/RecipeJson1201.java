package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.DataResult;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.conditions.WithConditions;

/**
 * Stand-in of 1.20.1's {@code RecipeManager.fromJson} (1.21.1 reads recipes with a codec). A legacy mixin of that method moves here (C row of
 * mixin-targets.tsv); the layer then asks it for every recipe file read, with the recipe already decoded. Hooks that change what comes back or the
 * recipe itself work; a hook that changes the JSON before it is read has no effect.
 */
public final class RecipeJson1201 {
    private static final ThreadLocal<Recipe<?>> READ = new ThreadLocal<>();

    private RecipeJson1201() {}

    public static Recipe<?> fromJson(ResourceLocation id, JsonObject json, ICondition.IContext context) {
        return READ.get();
    }

    /** Wraps the result of {@code Recipe.CONDITIONAL_CODEC.parse} in {@code RecipeManager.apply}. */
    @SuppressWarnings("unchecked")
    public static DataResult<?> hooked(ResourceLocation id, Object json, DataResult<?> result) {
        if (!MixedIn1201.any(RecipeJson1201.class) || !(json instanceof JsonElement element) || !element.isJsonObject()) return result;
        return result.map(o -> !(o instanceof Optional<?> found) ? o : found.map(w -> {
            WithConditions<Object> with = (WithConditions<Object>) w;
            READ.set((Recipe<?>) with.carrier());
            try {
                return new WithConditions<>(with.conditions(), (Object) fromJson(id, element.getAsJsonObject(), ICondition.IContext.EMPTY));
            } finally {
                READ.remove();
            }
        }));
    }
}
