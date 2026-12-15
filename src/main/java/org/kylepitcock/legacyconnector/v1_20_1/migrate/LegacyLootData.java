package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Stands in for {@code net.minecraft.world.level.storage.loot.LootDataManager} (1.20.1, removed) and 1.19.2's {@code LootTables}: the loot tables
 * come from reloadable registries now (the running server's, or those of a data load just finished, before the server exists). Only the table lookups
 * mods used are offered.
 */
public final class LegacyLootData {
    /** The registries read, each time (the server's change with every reload); null: an empty manager. */
    private final Supplier<ReloadableServerRegistries.Holder> registries;

    /** {@code new LootDataManager()}: an empty one that nothing loads into (mods make it where there is no server, on a remote client). */
    public LegacyLootData() {
        this.registries = null;
    }

    LegacyLootData(MinecraftServer server) {
        this.registries = server == null ? null : server::reloadableRegistries;
    }

    /** The loot data of one data load ({@code ReloadableServerResources.fullRegistries()}). */
    LegacyLootData(ReloadableServerRegistries.Holder holder) {
        this.registries = holder == null ? null : () -> holder;
    }

    private ReloadableServerRegistries.Holder holder() {
        return registries == null ? null : registries.get();
    }

    /** {@code getKeys(type)}: the ids of the loaded loot data of one type. */
    public java.util.Collection<ResourceLocation> getKeys(net.minecraft.world.level.storage.loot.LootDataType<?> type) {
        ReloadableServerRegistries.Holder h = holder();
        if (h == null) return java.util.List.of();
        return h.getKeys(type.registryKey());
    }

    /** {@code getElementOptional(type, id)}: one loaded loot table, predicate or modifier. */
    @SuppressWarnings("unchecked")
    public <T> java.util.Optional<T> getElementOptional(net.minecraft.world.level.storage.loot.LootDataType<T> type, ResourceLocation id) {
        ReloadableServerRegistries.Holder h = holder();
        if (h == null) return java.util.Optional.empty();
        return (java.util.Optional<T>) h.get().registryOrThrow((ResourceKey<net.minecraft.core.Registry<T>>) type.registryKey()).getOptional(id);
    }

    /** 1.19.2 {@code ItemModifierManager.get(id)}: a loaded item modifier, or null. */
    public net.minecraft.world.level.storage.loot.functions.LootItemFunction getItemModifier(ResourceLocation id) {
        ReloadableServerRegistries.Holder h = holder();
        if (h == null) return null;
        return h.get().registryOrThrow(Registries.ITEM_MODIFIER).getOptional(id).orElse(null);
    }

    /** 1.19.2 {@code PredicateManager.get(id)}: a loaded predicate, or null. */
    public net.minecraft.world.level.storage.loot.predicates.LootItemCondition getPredicate(ResourceLocation id) {
        ReloadableServerRegistries.Holder h = holder();
        if (h == null) return null;
        return h.get().registryOrThrow(Registries.PREDICATE).getOptional(id).orElse(null);
    }

    /** {@code getLootTable(id)} (1.19.2: {@code LootTables.get(id)}). */
    public LootTable getLootTable(ResourceLocation id) {
        ReloadableServerRegistries.Holder h = holder();
        if (h == null) return LootTable.EMPTY;
        return h.getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
    }
}
