package org.kylepitcock.legacyconnector.core.scripts;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Crafting recipes of legacy scripts whose ingredients say what they leave in the grid (CraftTweaker / MineTweaker transformers):
 * {@code legacyconnector:script_shaped} and {@code script_shapeless} are the vanilla recipes plus a {@code remainders} list. Each rule names an
 * ingredient and what a slot it matches holds after crafting: {@code keep} (reuse, giveBack), {@code none} (noReturn), {@code damage}
 * (transformDamage: the item loses {@code damage} durability and breaks at its maximum) or {@code replace} (transformReplace: {@code item}).
 * Slots no rule matches keep the vanilla remainder (an emptied bucket, ...).
 */
public final class ScriptCraftingRecipe {
    private ScriptCraftingRecipe() {}

    /** One remainder rule. */
    public record Rule(Ingredient ingredient, String kind, int damage, ItemStack item) {
        public static final Codec<Rule> CODEC = RecordCodecBuilder.create(i -> i.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(Rule::ingredient),
                Codec.STRING.fieldOf("kind").forGetter(Rule::kind),
                Codec.INT.optionalFieldOf("damage", 1).forGetter(Rule::damage),
                ItemStack.OPTIONAL_CODEC.optionalFieldOf("item", ItemStack.EMPTY).forGetter(Rule::item)).apply(i, Rule::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Rule> STREAM = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, Rule::ingredient,
                ByteBufCodecs.STRING_UTF8, Rule::kind,
                ByteBufCodecs.VAR_INT, Rule::damage,
                ItemStack.OPTIONAL_STREAM_CODEC, Rule::item,
                Rule::new);

        /** What a slot holding {@code stack} holds after crafting under this rule. */
        public ItemStack remainder(ItemStack stack) {
            return switch (kind) {
                case "keep" -> stack.copyWithCount(1);
                case "damage" -> {
                    ItemStack copy = stack.copyWithCount(1);
                    if (!copy.isDamageableItem()) yield copy;
                    int damaged = copy.getDamageValue() + Math.max(1, damage);
                    if (damaged >= copy.getMaxDamage()) yield ItemStack.EMPTY; // used up, as the legacy transformer broke it
                    copy.setDamageValue(damaged);
                    yield copy;
                }
                case "replace" -> item.copy();
                default -> ItemStack.EMPTY; // "none"
            };
        }
    }

    /** The vanilla remainders with the rules applied: the first rule whose ingredient takes a slot's stack decides that slot. */
    public static NonNullList<ItemStack> apply(List<Rule> rules, CraftingInput input, NonNullList<ItemStack> remainders) {
        for (int slot = 0; slot < input.size() && slot < remainders.size(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (stack.isEmpty()) continue;
            for (Rule rule : rules) {
                if (rule.ingredient().test(stack)) {
                    remainders.set(slot, rule.remainder(stack));
                    break;
                }
            }
        }
        return remainders;
    }

    public static final DeferredRegister<RecipeSerializer<?>> REGISTER = DeferredRegister.create(Registries.RECIPE_SERIALIZER, "legacyconnector");

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<Shaped>> SHAPED = REGISTER.register("script_shaped",
            () -> new RecipeSerializer<>() {
                @Override public MapCodec<Shaped> codec() { return Shaped.CODEC; }
                @Override public StreamCodec<RegistryFriendlyByteBuf, Shaped> streamCodec() { return Shaped.STREAM; }
            });
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<Shapeless>> SHAPELESS = REGISTER.register("script_shapeless",
            () -> new RecipeSerializer<>() {
                @Override public MapCodec<Shapeless> codec() { return Shapeless.CODEC; }
                @Override public StreamCodec<RegistryFriendlyByteBuf, Shapeless> streamCodec() { return Shapeless.STREAM; }
            });

    public static void register(IEventBus modBus) {
        REGISTER.register(modBus);
        ScriptIngredient.REGISTER.register(modBus);
        ScriptLootModifier.REGISTER.register(modBus);
    }

    /** A vanilla shaped recipe with remainder rules. */
    public static final class Shaped extends ShapedRecipe {
        static final MapCodec<Shaped> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                RecipeSerializer.SHAPED_RECIPE.codec().forGetter(r -> r.delegate),
                Rule.CODEC.listOf().fieldOf("remainders").forGetter(r -> r.rules)).apply(i, Shaped::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Shaped> STREAM = StreamCodec.composite(
                RecipeSerializer.SHAPED_RECIPE.streamCodec(), r -> r.delegate,
                Rule.STREAM.apply(ByteBufCodecs.list()), r -> r.rules,
                Shaped::new);

        private final ShapedRecipe delegate;
        private final List<Rule> rules;

        public Shaped(ShapedRecipe delegate, List<Rule> rules) {
            super(delegate.getGroup(), delegate.category(), delegate.pattern, delegate.getResultItem(null), delegate.showNotification());
            this.delegate = delegate;
            this.rules = List.copyOf(rules);
        }

        public List<Rule> rules() {
            return rules;
        }

        @Override
        public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
            return apply(rules, input, super.getRemainingItems(input));
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return SHAPED.get();
        }
    }

    /** A vanilla shapeless recipe with remainder rules. */
    public static final class Shapeless extends ShapelessRecipe {
        static final MapCodec<Shapeless> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                RecipeSerializer.SHAPELESS_RECIPE.codec().forGetter(r -> r.delegate),
                Rule.CODEC.listOf().fieldOf("remainders").forGetter(r -> r.rules)).apply(i, Shapeless::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Shapeless> STREAM = StreamCodec.composite(
                RecipeSerializer.SHAPELESS_RECIPE.streamCodec(), r -> r.delegate,
                Rule.STREAM.apply(ByteBufCodecs.list()), r -> r.rules,
                Shapeless::new);

        private final ShapelessRecipe delegate;
        private final List<Rule> rules;

        public Shapeless(ShapelessRecipe delegate, List<Rule> rules) {
            super(delegate.getGroup(), delegate.category(), delegate.getResultItem(null), delegate.getIngredients());
            this.delegate = delegate;
            this.rules = List.copyOf(rules);
        }

        public List<Rule> rules() {
            return rules;
        }

        @Override
        public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
            return apply(rules, input, super.getRemainingItems(input));
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return SHAPELESS.get();
        }
    }
}
