package org.kylebeep.legacyconnector.v1_13_2.migrate;

import net.minecraft.resources.ResourceLocation;

/** 1.13's {@code LootTableList} fields 1.14 dropped (an entity's table comes from its type since), by SRG id, under the names the tables have today. */
public final class Loot1132 {
    private Loot1132() {}

    public static ResourceLocation table(String field) {
        return ResourceLocation.withDefaultNamespace(switch (field) {
            case "field_186423_e" -> "chests/village/village_weaponsmith";
            case "field_186432_n" -> "entities/witch";
            case "field_186433_o" -> "entities/blaze";
            case "field_186434_p" -> "entities/creeper";
            case "field_186435_q" -> "entities/spider";
            case "field_186436_r" -> "entities/cave_spider";
            case "field_186437_s" -> "entities/giant";
            case "field_186438_t" -> "entities/silverfish";
            case "field_186439_u" -> "entities/enderman";
            case "field_186440_v" -> "entities/guardian";
            case "field_186441_w" -> "entities/elder_guardian";
            case "field_186442_x" -> "entities/shulker";
            case "field_186443_y" -> "entities/iron_golem";
            case "field_186444_z" -> "entities/snow_golem";
            case "field_186393_A" -> "entities/rabbit";
            case "field_186394_B" -> "entities/chicken";
            case "field_203250_E" -> "entities/phantom";
            case "field_186395_C" -> "entities/pig";
            case "field_189969_E" -> "entities/polar_bear";
            case "field_186396_D" -> "entities/horse";
            case "field_191190_H" -> "entities/donkey";
            case "field_191191_I" -> "entities/mule";
            case "field_186397_E" -> "entities/zombie_horse";
            case "field_186398_F" -> "entities/skeleton_horse";
            case "field_186399_G" -> "entities/cow";
            case "field_186400_H" -> "entities/mooshroom";
            case "field_186401_I" -> "entities/wolf";
            case "field_186402_J" -> "entities/ocelot";
            case "field_186403_K" -> "entities/sheep";
            case "field_186377_ab" -> "entities/bat";
            case "field_186378_ac" -> "entities/slime";
            case "field_186379_ad" -> "entities/magma_cube";
            case "field_186380_ae" -> "entities/ghast";
            case "field_186381_af" -> "entities/squid";
            case "field_186382_ag" -> "entities/endermite";
            case "field_186383_ah" -> "entities/zombie";
            case "field_186384_ai" -> "entities/zombified_piglin";
            case "field_186385_aj" -> "entities/skeleton";
            case "field_186386_ak" -> "entities/wither_skeleton";
            case "field_189968_an" -> "entities/stray";
            case "field_191182_ar" -> "entities/husk";
            case "field_191183_as" -> "entities/zombie_villager";
            case "field_191184_at" -> "entities/villager";
            case "field_191185_au" -> "entities/evoker";
            case "field_191186_av" -> "entities/vindicator";
            case "field_191187_aw" -> "entities/llama";
            case "field_192561_ax" -> "entities/parrot";
            case "field_203812_az" -> "entities/pufferfish";
            case "field_191188_ax" -> "entities/vex";
            case "field_191189_ay" -> "entities/ender_dragon";
            case "field_203249_aB" -> "entities/turtle";
            case "field_203810_aD" -> "entities/salmon";
            case "field_203811_aE" -> "entities/cod";
            case "field_204311_aI" -> "entities/tropical_fish";
            case "field_204770_aM" -> "entities/drowned";
            case "field_205214_aN" -> "entities/dolphin";
            default -> throw new IllegalArgumentException("not a 1.13 loot table: " + field);
        });
    }

    /**
     * {@code pool.getEntry(name)}: Forge named an entry after its item or table ("empty" for an empty one) and numbered a name that came again
     * ({@code name#0}, {@code name#1}, ...). A name a table's own file gave ({@code entryName}) is not kept by the game.
     */
    public static net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer getEntry(net.minecraft.world.level.storage.loot.LootPool pool, String name) {
        java.util.Set<String> used = new java.util.HashSet<>();
        for (var entry : pool.entries) {
            String base = entryName(entry);
            String own = base;
            for (int i = 0; !used.add(own); ++i) own = base + "#" + i;
            if (own.equals(name)) return entry;
        }
        return null;
    }

    private static String entryName(net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer entry) {
        // the item and the table are private: the entry as it is written to a file names them
        var written = net.minecraft.world.level.storage.loot.entries.LootPoolEntries.CODEC.encodeStart(
                org.kylebeep.legacyconnector.v1_20_1.migrate.MigrateContext.registries().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE), entry);
        var json = written.result().filter(com.google.gson.JsonElement::isJsonObject).map(com.google.gson.JsonElement::getAsJsonObject).orElse(null);
        if (json == null) return "null";
        for (String key : new String[] {"name", "value"}) {
            if (json.has(key) && json.get(key).isJsonPrimitive()) return json.get(key).getAsString();
        }
        return entry instanceof net.minecraft.world.level.storage.loot.entries.EmptyLootItem ? "empty" : "null";
    }

    /** {@code entry.weight}: 1.13's entries all had one; 1.14 gave it to the single ones only. */
    public static int weight(net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer entry) {
        return entry instanceof net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer single ? single.weight : 1;
    }

    public static void setWeight(net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer entry, int weight) {
        if (entry instanceof net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer single) single.weight = weight;
    }

    // ------------------------------------------------------------------ loot made in code

    /** {@code builder.withPlayer(player)}: who killed it. */
    public static org.kylebeep.legacyconnector.v1_19_2.migrate.LegacyLootContextBuilder1192 withPlayer(
            org.kylebeep.legacyconnector.v1_19_2.migrate.LegacyLootContextBuilder1192 builder, net.minecraft.world.entity.player.Player player) {
        return builder.withOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.LAST_DAMAGE_PLAYER, player);
    }

    /** {@code builder.withLootedEntity(entity)}; later loot also asks where that is. */
    public static org.kylebeep.legacyconnector.v1_19_2.migrate.LegacyLootContextBuilder1192 withLooted(
            org.kylebeep.legacyconnector.v1_19_2.migrate.LegacyLootContextBuilder1192 builder, net.minecraft.world.entity.Entity entity) {
        return builder.withOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, entity)
                .withOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, entity == null ? null : entity.position());
    }

    /** {@code table.generateLootForPools(random, context)}: the context has a random of its own since 1.14. */
    public static java.util.List<net.minecraft.world.item.ItemStack> roll(net.minecraft.world.level.storage.loot.LootTable table, java.util.Random random,
            net.minecraft.world.level.storage.loot.LootContext context) {
        java.util.List<net.minecraft.world.item.ItemStack> out = new java.util.ArrayList<>();
        table.getRandomItems(context, out::add);
        return out;
    }

    /** {@code new LootEntryItem(item, weight, quality, functions, conditions, name)}: an entry has no name any more. */
    public static net.minecraft.world.level.storage.loot.entries.LootItem item(net.minecraft.world.item.Item item, int weight, int quality,
            net.minecraft.world.level.storage.loot.functions.LootItemFunction[] functions,
            net.minecraft.world.level.storage.loot.predicates.LootItemCondition[] conditions, String name) {
        var builder = net.minecraft.world.level.storage.loot.entries.LootItem.lootTableItem(item).setWeight(weight).setQuality(quality);
        for (var function : functions) builder.apply(() -> function);
        for (var condition : conditions) builder.when(() -> condition);
        return (net.minecraft.world.level.storage.loot.entries.LootItem) builder.build();
    }

    /** {@code new SetCount(conditions, range)}. */
    public static net.minecraft.world.level.storage.loot.functions.SetItemCountFunction count(net.minecraft.world.level.storage.loot.predicates.LootItemCondition[] conditions,
            net.minecraft.world.level.storage.loot.providers.number.UniformGenerator range) {
        var builder = net.minecraft.world.level.storage.loot.functions.SetItemCountFunction.setCount(range);
        for (var condition : conditions) builder.when(() -> condition);
        return (net.minecraft.world.level.storage.loot.functions.SetItemCountFunction) builder.build();
    }

    /** {@code new LootPool(entries, conditions, rolls, bonusRolls, name)}. */
    public static net.minecraft.world.level.storage.loot.LootPool pool(net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer[] entries,
            net.minecraft.world.level.storage.loot.predicates.LootItemCondition[] conditions, net.minecraft.world.level.storage.loot.providers.number.UniformGenerator rolls,
            net.minecraft.world.level.storage.loot.providers.number.UniformGenerator bonus, String name) {
        var builder = net.minecraft.world.level.storage.loot.LootPool.lootPool().setRolls(rolls).setBonusRolls(bonus).name(name);
        for (var condition : conditions) builder.when(() -> condition);
        var pool = builder.build();
        org.kylebeep.legacyconnector.v1_20_1.migrate.Round6Compat.setPoolEntries(pool, entries);
        return pool;
    }

    /** Forge's {@code pool.addEntry(entry)}. */
    public static void addEntry(net.minecraft.world.level.storage.loot.LootPool pool, net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer entry) {
        var entries = new java.util.ArrayList<>(pool.entries);
        entries.add(entry);
        org.kylebeep.legacyconnector.v1_20_1.migrate.Round6Compat.setPoolEntries(pool,
                entries.toArray(net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer[]::new));
    }

    /** The random numbers a function works with: the context's. */
    public static java.util.Random random(net.minecraft.world.level.storage.loot.LootContext context) {
        return org.kylebeep.legacyconnector.v1_18_2.migrate.Random1182.random(context.getRandom());
    }

    /** {@code function.apply(stack, random, context)}: the work alone; the caller asked for the conditions itself. */
    public static net.minecraft.world.item.ItemStack apply(net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction function,
            net.minecraft.world.item.ItemStack stack, java.util.Random random, net.minecraft.world.level.storage.loot.LootContext context) {
        try {
            return (net.minecraft.world.item.ItemStack) Work.RUN.invokeExact(function, stack, context);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    /** {@code function.getConditions()}. */
    public static net.minecraft.world.level.storage.loot.predicates.LootItemCondition[] conditions(
            net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction function) {
        try {
            return ((java.util.List<?>) Work.CONDITIONS.invoke(function)).toArray(new net.minecraft.world.level.storage.loot.predicates.LootItemCondition[0]);
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    /** The game keeps both to a function and its subclasses. */
    private static final class Work {
        static final java.lang.invoke.MethodHandle RUN, CONDITIONS;

        static {
            Class<?> type = net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction.class;
            try {
                var lookup = java.lang.invoke.MethodHandles.privateLookupIn(type, java.lang.invoke.MethodHandles.lookup());
                RUN = lookup.findVirtual(type, "run", java.lang.invoke.MethodType.methodType(net.minecraft.world.item.ItemStack.class,
                        net.minecraft.world.item.ItemStack.class, net.minecraft.world.level.storage.loot.LootContext.class));
                CONDITIONS = lookup.findGetter(type, "predicates", java.util.List.class);
            } catch (ReflectiveOperationException e) {
                throw new ExceptionInInitializerError(e);
            }
        }
    }
}
