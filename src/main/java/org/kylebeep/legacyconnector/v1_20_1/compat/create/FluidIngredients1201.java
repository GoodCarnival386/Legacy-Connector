package org.kylebeep.legacyconnector.v1_20_1.compat.create;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/**
 * Create 0.5's {@code FluidIngredient} for addons built against it: Create 6 has none and takes NeoForge's {@code SizedFluidIngredient}, which an
 * addon's references become ({@code lib-classes.tsv}); these are the old methods ({@code lib-calls.tsv}).
 */
public final class FluidIngredients1201 {
    private FluidIngredients1201() {}

    public static SizedFluidIngredient fromFluid(Fluid fluid, int amount) {
        return SizedFluidIngredient.of(fluid, amount);
    }

    public static SizedFluidIngredient fromTag(TagKey<Fluid> tag, int amount) {
        return SizedFluidIngredient.of(tag, amount);
    }

    public static int getRequiredAmount(SizedFluidIngredient ingredient) {
        return ingredient.amount();
    }

    public static List<FluidStack> getMatchingFluidStacks(SizedFluidIngredient ingredient) {
        return Arrays.asList(ingredient.getFluids());
    }

    /** Reads Create 0.5's {@code {"fluid"|"fluidTag", "amount"}} and the typed form the data converter writes. */
    public static SizedFluidIngredient deserialize(JsonElement json) {
        JsonObject o = json.getAsJsonObject();
        if (!o.has("type")) {
            JsonObject typed = new JsonObject();
            boolean single = o.has("fluid");
            typed.addProperty("type", single ? "neoforge:single" : "neoforge:tag");
            typed.addProperty("amount", o.has("amount") ? o.get("amount").getAsInt() : 1000);
            typed.add(single ? "fluid" : "tag", o.get(single ? "fluid" : "fluidTag"));
            o = typed;
        }
        return SizedFluidIngredient.FLAT_CODEC.parse(JsonOps.INSTANCE, o).getOrThrow(com.google.gson.JsonSyntaxException::new);
    }

    public static JsonObject serialize(SizedFluidIngredient ingredient) {
        return SizedFluidIngredient.FLAT_CODEC.encodeStart(JsonOps.INSTANCE, ingredient).getOrThrow(IllegalStateException::new).getAsJsonObject();
    }

    public static SizedFluidIngredient read(FriendlyByteBuf buffer) {
        return SizedFluidIngredient.STREAM_CODEC.decode(registry(buffer));
    }

    public static void write(SizedFluidIngredient ingredient, FriendlyByteBuf buffer) {
        SizedFluidIngredient.STREAM_CODEC.encode(registry(buffer), ingredient);
    }

    private static RegistryFriendlyByteBuf registry(FriendlyByteBuf buffer) {
        return buffer instanceof RegistryFriendlyByteBuf r ? r
                : new RegistryFriendlyByteBuf(buffer, RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
    }
}
