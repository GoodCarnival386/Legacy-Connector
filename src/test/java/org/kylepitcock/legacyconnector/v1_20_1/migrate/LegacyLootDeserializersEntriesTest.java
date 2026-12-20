package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import com.google.gson.Gson;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.providers.nbt.ContextNbtProvider;
import net.minecraft.world.level.storage.loot.providers.nbt.NbtProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** {@code Deserializers.createFunctionSerializer()} read single loot entries and NBT providers in 1.18.2 to 1.20.1 (Mantle's add_entry modifier). */
class LegacyLootDeserializersEntriesTest {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void theFunctionSerializerReadsAnEntryAndAnNbtProvider() {
        Gson gson = LegacyLootDeserializers.createFunctionSerializer().create();
        assertInstanceOf(EmptyLootItem.class, gson.fromJson("{\"type\":\"minecraft:empty\",\"weight\":1}", LootPoolEntryContainer.class));
        assertInstanceOf(ContextNbtProvider.class, gson.fromJson("{\"type\":\"minecraft:context\",\"target\":\"this\"}", NbtProvider.class));
    }
}
