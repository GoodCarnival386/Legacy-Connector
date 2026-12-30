package org.kylebeep.legacyconnector.v1_13_2.migrate;

import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import com.mojang.serialization.Codec;
import com.mojang.serialization.Decoder;
import com.mojang.serialization.Encoder;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntry;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryType;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * 1.13.2's {@code LootEntry} as a mod's own entry class extends it: a weight, a quality, conditions and a name, and {@code addLoot}, which puts what the
 * entry gives into a list. 1.14 made it a kind of entry container. The loader gives such classes this super class ({@code LootEntry1132Pass}).
 */
public abstract class LootEntry1132 extends LootPoolSingletonContainer {
    /** An entry made in code is written to no file; a table that holds one says so when somebody tries. */
    private static final LootPoolEntryType TYPE = new LootPoolEntryType(MapCodec.assumeMapUnsafe(Codec.of(Encoder.<LootEntry1132>error("a 1.13.2 loot entry made in code"),
            Decoder.<LootEntry1132>error("a 1.13.2 loot entry made in code"))));

    /** The fields a subclass reads. */
    protected final int field_186364_c, field_186365_d;
    protected final LootItemCondition[] field_186366_e;
    protected final String entryName;

    protected LootEntry1132(int weight, int quality, LootItemCondition[] conditions, String name) {
        super(weight, quality, List.of(conditions), List.of());
        field_186364_c = weight;
        field_186365_d = quality;
        field_186366_e = conditions;
        entryName = name;
        LootCode1132.name(this, name);
    }

    /** {@code getEffectiveWeight}. */
    public int func_186361_a(float luck) {
        return Math.max(Mth.floor(weight + quality * luck), 0);
    }

    /** {@code addLoot}. */
    public abstract void func_186363_a(Collection<ItemStack> stacks, Random random, LootContext context);

    /** {@code serialize}. */
    protected abstract void func_186362_a(JsonObject json, JsonSerializationContext context);

    public String getEntryName() {
        return entryName;
    }

    @Override
    protected void createItemStack(Consumer<ItemStack> stacks, LootContext context) {
        List<ItemStack> given = new ArrayList<>();
        func_186363_a(given, Loot1132.random(context), context);
        given.forEach(stacks);
    }

    @Override
    public boolean expand(LootContext context, Consumer<LootPoolEntry> entries) {
        if (!canRun(context)) return false;
        entries.accept(new LootPoolEntry() {
            @Override
            public int getWeight(float luck) {
                return func_186361_a(luck);
            }

            @Override
            public void createItemStack(Consumer<ItemStack> stacks, LootContext of) {
                LootEntry1132.this.createItemStack(stacks, of);
            }
        });
        return true;
    }

    @Override
    public LootPoolEntryType getType() {
        return TYPE;
    }
}
