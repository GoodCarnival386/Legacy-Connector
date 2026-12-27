package org.kylebeep.legacyconnector.v1_13_2.migrate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import net.minecraft.world.level.storage.loot.functions.EnchantWithLevelsFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import org.kylebeep.legacyconnector.v1_19_2.migrate.LegacyLootContextBuilder1192;
import org.kylebeep.legacyconnector.v1_20_1.migrate.Round11Compat;

/**
 * Loot made in a mod's code as 1.13.2 had it: entries and pools built with their constructors, a pool that takes further entries after it was made,
 * entries found by their name, and the context's killer. 1.14 made builders of them.
 */
public final class LootCode1132 {
    /** The names the mods' own entries were made with; an entry of the game has none any more. */
    private static final Map<LootPoolEntryContainer, String> NAMES = Collections.synchronizedMap(new WeakHashMap<>());

    private LootCode1132() {}

    /** {@code new LootEntryItem(item, weight, quality, functions, conditions, name)}. */
    public static LootItem item(Item item, int weight, int quality, LootItemFunction[] functions, LootItemCondition[] conditions, String name) {
        LootPoolSingletonContainer.Builder<?> builder = LootItem.lootTableItem(item).setWeight(weight).setQuality(quality);
        for (LootItemCondition condition : conditions) builder.when(() -> condition);
        for (LootItemFunction function : functions) builder.apply(() -> function);
        LootItem entry = (LootItem) builder.build();
        if (name != null) NAMES.put(entry, name);
        return entry;
    }

    /** {@code new LootPool(entries, conditions, rolls, bonusRolls, name)}: a pool had no functions of its own. */
    public static LootPool pool(LootPoolEntryContainer[] entries, LootItemCondition[] conditions, NumberProvider rolls, NumberProvider bonusRolls,
            String name) {
        return Round11Compat.newPool(entries, conditions, new LootItemFunction[0], rolls, bonusRolls, name);
    }

    /** {@code pool.addEntry(entry)}. */
    public static void addEntry(LootPool pool, LootPoolEntryContainer entry) {
        List<LootPoolEntryContainer> entries = new ArrayList<>(pool.entries);
        entries.add(entry);
        pool.entries = List.copyOf(entries);
    }

    /** {@code pool.getEntry(name)}: by the name a mod gave, else by the item's id, which is what 1.13's own tables named their entries. */
    public static LootPoolEntryContainer getEntry(LootPool pool, String name) {
        for (LootPoolEntryContainer entry : pool.entries) {
            if (name.equals(NAMES.get(entry))) return entry;
        }
        for (LootPoolEntryContainer entry : pool.entries) {
            if (entry instanceof LootItem item && BuiltInRegistries.ITEM.getKey(item.item.value()).toString().equals(name)) return entry;
        }
        return null;
    }

    /** {@code entry.weight}; a group of entries has none. */
    public static int weight(LootPoolEntryContainer entry) {
        return entry instanceof LootPoolSingletonContainer single ? single.weight : 0;
    }

    /** {@code new SetCount(conditions, range)}. */
    public static SetItemCountFunction setCount(LootItemCondition[] conditions, NumberProvider count) {
        var builder = SetItemCountFunction.setCount(count);
        for (LootItemCondition condition : conditions) builder.when(() -> condition);
        return (SetItemCountFunction) builder.build();
    }

    /** {@code new EnchantWithLevels(conditions, levels, treasure)}. The result can be the stand-in that looks the enchantments up when it rolls. */
    public static LootItemFunction enchantWithLevels(LootItemCondition[] conditions, NumberProvider levels, boolean treasure) {
        EnchantWithLevelsFunction.Builder builder = Round11Compat.enchantWithLevels(levels);
        if (treasure) builder = Round11Compat.allowTreasure(builder);
        for (LootItemCondition condition : conditions) builder.when(() -> condition);
        return builder.build();
    }

    /** {@code lootContext.getKiller()}. */
    public static Entity killer(LootContext context) {
        return context.getParamOrNull(LootContextParams.ATTACKING_ENTITY);
    }

    /** {@code lootContextBuilder.withDamageSource(source)}: the killer and what hit came with it. */
    public static LegacyLootContextBuilder1192 damageSource(LegacyLootContextBuilder1192 builder, DamageSource source) {
        builder.withOptionalParameter(LootContextParams.DAMAGE_SOURCE, source);
        builder.withOptionalParameter(LootContextParams.ATTACKING_ENTITY, source.getEntity());
        return builder.withOptionalParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, source.getDirectEntity());
    }
}
