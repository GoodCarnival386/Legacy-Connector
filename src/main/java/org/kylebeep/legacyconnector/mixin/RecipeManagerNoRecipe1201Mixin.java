package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.serialization.DataResult;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.world.item.crafting.RecipeManager;
import org.kylebeep.legacyconnector.v1_20_1.migrate.RecipeCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A translated mod's recipe serializer that answers null has no recipe for this file (its own check does not hold, a disabled kind of item): Forge 1.20.1
 * went on without a word. It is skipped like a recipe whose conditions do not hold, instead of an error with a stack trace for each.
 */
@Mixin(RecipeManager.class)
public abstract class RecipeManagerNoRecipe1201Mixin {
    @WrapOperation(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/serialization/DataResult;getOrThrow(Ljava/util/function/Function;)Ljava/lang/Object;"), require = 0)
    private Object legacyconnector$noRecipe(DataResult<?> decoded, Function<String, ?> exception, Operation<Object> original) {
        return RecipeCompat.answeredNoRecipe(decoded) ? Optional.empty() : original.call(decoded, exception);
    }
}
