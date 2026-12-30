package org.kylebeep.legacyconnector.v1_7_10.bridge;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemEnchantedBook;
import legacyconnector.v1_7_10.net.minecraft.util.WeightedRandomChestContent;
import legacyconnector.v1_7_10.net.minecraftforge.common.ChestGenHooks;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntry;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryType;
import org.kylebeep.legacyconnector.core.data.CodeOnlyLoot;

/**
 * A chest entry whose item says itself what lies in the chest ({@code Item.getChestGenBase}). As in {@code ChestGenHooks.getItems} the item is asked once for
 * each chest: all draws of that chest have the same answer, its weight counts, and with null the chest's list goes without the entry.
 */
final class RolledChestEntry1710 extends LootPoolEntryContainer {
    private static final LootPoolEntryType TYPE = new LootPoolEntryType(CodeOnlyLoot.<RolledChestEntry1710>codec("a 1.7.10 chest entry whose item rolls itself"));

    private final ChestGenHooks chest;
    private final WeightedRandomChestContent entry;
    /** The answers for the chests being filled; a chest is one loot context. */
    private final Map<LootContext, Optional<Rolled>> answers = Collections.synchronizedMap(new WeakHashMap<>());

    private RolledChestEntry1710(ChestGenHooks chest, WeightedRandomChestContent entry) {
        super(List.of());
        this.chest = chest;
        this.entry = entry;
    }

    static LootPoolEntryContainer.Builder<?> builder(ChestGenHooks chest, WeightedRandomChestContent entry) {
        return new Builder(chest, entry);
    }

    /** Whether the item has an answer of its own. */
    static boolean rolls(Item item) {
        if (item instanceof ItemEnchantedBook) return true; // enchanted anew by Item itself
        try {
            return item.getClass().getMethod("getChestGenBase", ChestGenHooks.class, Random.class, WeightedRandomChestContent.class).getDeclaringClass() != Item.class;
        } catch (NoSuchMethodException | LinkageError e) {
            return true; // asking an item without one gives the entry back
        }
    }

    @Override
    public boolean expand(LootContext context, Consumer<LootPoolEntry> out) {
        Optional<Rolled> answer = answers.get(context);
        if (answer == null) {
            var rolled = chest.mcc$roll(entry, new Random(context.getRandom().nextLong()));
            answer = rolled == null || rolled.theItemId == null || rolled.itemWeight <= 0 ? Optional.empty() : Optional.of(new Rolled(rolled));
            answers.put(context, answer);
        }
        answer.ifPresent(out);
        return true;
    }

    @Override
    public LootPoolEntryType getType() {
        return TYPE;
    }

    private record Rolled(WeightedRandomChestContent content) implements LootPoolEntry {
        @Override
        public int getWeight(float luck) {
            return content.itemWeight;
        }

        @Override
        public void createItemStack(Consumer<ItemStack> out, LootContext context) {
            ItemStack stack = content.theItemId.mcc$modern();
            if (stack.isEmpty()) return;
            int min = Math.max(1, content.theMinimumChanceToGenerateItem), max = Math.max(min, content.theMaximumChanceToGenerateItem);
            out.accept(stack.copyWithCount(min + context.getRandom().nextInt(max - min + 1)));
        }
    }

    private static final class Builder extends LootPoolEntryContainer.Builder<Builder> {
        private final ChestGenHooks chest;
        private final WeightedRandomChestContent entry;

        Builder(ChestGenHooks chest, WeightedRandomChestContent entry) {
            this.chest = chest;
            this.entry = entry;
        }

        @Override
        protected Builder getThis() {
            return this;
        }

        @Override
        public LootPoolEntryContainer build() {
            return new RolledChestEntry1710(chest, entry);
        }
    }
}
