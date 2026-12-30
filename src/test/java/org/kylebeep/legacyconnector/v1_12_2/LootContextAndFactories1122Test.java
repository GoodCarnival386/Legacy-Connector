package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.function.BooleanSupplier;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.world.storage.loot.LootEntry;
import legacyconnector.v1_12_2.net.minecraft.world.storage.loot.LootPool;
import legacyconnector.v1_12_2.net.minecraftforge.common.ForgeHooks;
import legacyconnector.v1_12_2.net.minecraftforge.common.crafting.CraftingHelper;
import legacyconnector.v1_12_2.net.minecraftforge.common.crafting.IConditionFactory;
import legacyconnector.v1_12_2.net.minecraftforge.common.crafting.JsonContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Private parts of Forge that mods reach by reflection: the context of a loot table being read, and the factories of a JSON file of their own. */
class LootContextAndFactories1122Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static ThreadLocal<Deque<Object>> tables;

    @SuppressWarnings("unchecked")
    private static void reading(String table, boolean custom) throws ReflectiveOperationException {
        var field = ForgeHooks.class.getDeclaredField("lootContext");
        field.setAccessible(true);
        tables = (ThreadLocal<Deque<Object>>) field.get(null);
        if (tables.get() == null) tables.set(new ArrayDeque<>());
        var made = Class.forName(ForgeHooks.class.getName() + "$LootTableContext").getDeclaredConstructor(ResourceLocation.class, boolean.class);
        made.setAccessible(true);
        tables.get().push(made.newInstance(new ResourceLocation(table), custom));
    }

    @AfterEach
    void done() {
        if (tables != null) tables.remove();
    }

    private static JsonObject json(String text) {
        return JsonParser.parseString(text).getAsJsonObject();
    }

    @Test
    void theGamesPoolsAndEntriesGetNames() throws Exception {
        reading("minecraft:chests/one", false);
        assertEquals("main", ForgeHooks.readPoolName(json("{}")));
        assertEquals("a:b", ForgeHooks.readLootEntryName(json("{\"name\":\"a:b\"}"), "item"));
        assertEquals("a:b#0", ForgeHooks.readLootEntryName(json("{\"name\":\"a:b\"}"), "item"));
        assertEquals("a:b#1", ForgeHooks.readLootEntryName(json("{\"name\":\"a:b\"}"), "item"));
        assertEquals("empty", ForgeHooks.readLootEntryName(json("{}"), "empty"));
        assertEquals("own", ForgeHooks.readLootEntryName(json("{\"entryName\":\"own\",\"name\":\"a:b\"}"), "item"));
        assertEquals("pool1", ForgeHooks.readPoolName(json("{}")));
        assertEquals("a:b", ForgeHooks.readLootEntryName(json("{\"name\":\"a:b\"}"), "item"), "each pool counts for itself");
        assertEquals("mine", ForgeHooks.readPoolName(json("{\"name\":\"mine\"}")));
    }

    @Test
    void aModsPoolsNeedNamesAndCustomOnesDoNot() throws Exception {
        reading("example:chests/one", false);
        assertThrows(JsonParseException.class, () -> ForgeHooks.readPoolName(json("{}")));
        assertEquals("a:b", ForgeHooks.readLootEntryName(json("{\"name\":\"a:b\"}"), "item"));
        assertThrows(JsonParseException.class, () -> ForgeHooks.readLootEntryName(json("{\"name\":\"a:b\"}"), "item"));
        reading("example:chests/two", true);
        assertTrue(ForgeHooks.readPoolName(json("{}")).startsWith("custom#"));
        assertTrue(ForgeHooks.readLootEntryName(json("{\"name\":\"a:b\"}"), "item").startsWith("custom#"));
    }

    @Test
    void aTableBeingReadNamesItsPools() throws Exception {
        String pool = "{\"rolls\":1,\"entries\":[{\"type\":\"empty\"},{\"type\":\"empty\"}]}";
        var loot = new com.google.gson.GsonBuilder().registerTypeAdapter(LootPool.class, new LootPool.Serializer())
                .registerTypeAdapter(legacyconnector.v1_12_2.net.minecraft.world.storage.loot.RandomValueRange.class,
                        new legacyconnector.v1_12_2.net.minecraft.world.storage.loot.RandomValueRange.Serializer())
                .registerTypeHierarchyAdapter(LootEntry.class, new LootEntry.Serializer()).create();
        assertEquals("pool", loot.fromJson(pool, LootPool.class).getName(), "read by a mod itself, outside a table");
        reading("minecraft:chests/one", false);
        var first = loot.fromJson(pool, LootPool.class);
        assertEquals("main", first.getName());
        assertNotNull(first.getEntry("empty"));
        assertNotNull(first.getEntry("empty#0"), "a second one of the same name is numbered");
        var second = loot.fromJson(pool, LootPool.class);
        assertEquals("pool1", second.getName());
        assertNotNull(second.getEntry("empty"), "each pool counts for itself");
        assertThrows(JsonParseException.class, () -> loot.fromJson("{\"name\":\"x\",\"rolls\":1,\"entries\":[{\"type\":\"a_mods\"}]}", LootPool.class));
    }

    public static final class Always implements IConditionFactory {
        @Override
        public BooleanSupplier parse(JsonContext context, JsonObject json) {
            return () -> true;
        }
    }

    @Test
    void factoriesOfAFileOfTheModsOwn() throws Exception {
        Method load = CraftingHelper.class.getDeclaredMethod("loadFactories", JsonObject.class, JsonContext.class, CraftingHelper.FactoryLoader[].class);
        load.setAccessible(true);
        var loaders = new CraftingHelper.FactoryLoader[] {CraftingHelper.RECIPES, CraftingHelper.INGREDIENTS, CraftingHelper.CONDITIONS};
        load.invoke(null, json("{\"conditions\":{\"always\":\"" + Always.class.getName() + "\"}}"), new JsonContext("lctestaddon"), loaders);
        var field = CraftingHelper.class.getDeclaredField("conditions");
        field.setAccessible(true);
        assertInstanceOf(Always.class, ((Map<?, ?>) field.get(null)).remove(new ResourceLocation("lctestaddon", "always")));
        var wrong = assertThrows(InvocationTargetException.class, () -> load.invoke(null, json("{\"recipes\":{\"always\":\"" + Always.class.getName() + "\"}}"),
                new JsonContext("lctestaddon"), loaders));
        assertInstanceOf(JsonParseException.class, wrong.getCause());
    }
}
