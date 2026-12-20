package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/**
 * A legacy recipe unifier's hook on RecipeManager.apply: it sees its own version's JSON, and what it changes comes back in 1.21.1's shape. The case is
 * a pack's gear unification: a lead gear recipe of one mod whose result the unifier points at the preferred mod's lead gear.
 */
class LegacyRecipeJson1201Test {
    private static ResourceLocation id(String s) {
        return ResourceLocation.parse(s);
    }

    private static JsonObject json(String s) {
        return JsonParser.parseString(s).getAsJsonObject();
    }

    private static final String GEAR = "{\"type\":\"minecraft:crafting_shaped\",\"key\":{\"#\":{\"tag\":\"c:ingots/lead\"},\"i\":{\"tag\":\"c:nuggets/iron\"}},"
            + "\"pattern\":[\" # \",\"#i#\",\" # \"],\"result\":{\"id\":\"thermal:lead_gear\"}}";
    private static final String PLAIN = "{\"type\":\"minecraft:crafting_shapeless\",\"ingredients\":[{\"item\":\"minecraft:stick\"}],"
            + "\"result\":{\"count\":2,\"id\":\"minecraft:torch\"}}";

    @Test
    void theHookSeesItsOwnShapeAndItsEditComesBackInTheNewOne() {
        Map<ResourceLocation, JsonElement> real = new HashMap<>();
        real.put(id("thermal:parts/lead_gear"), json(GEAR));
        JsonObject plain = json(PLAIN);
        real.put(id("minecraft:torch_test"), plain);
        real.put(id("minecraft:gone"), json(PLAIN));

        Map<ResourceLocation, JsonElement> view = LegacyRecipeJson1201.enter(real);
        assertNotSame(real, view);
        JsonObject gear = view.get(id("thermal:parts/lead_gear")).getAsJsonObject();
        assertEquals("thermal:lead_gear", gear.getAsJsonObject("result").get("item").getAsString(), "a 1.20.1 result names its item under \"item\"");
        assertEquals("thermal:lead_gear", gear.getAsJsonObject("result").get("id").getAsString(),
                "and keeps \"id\" for 1.20.1 readers built on the item stack codec");
        assertEquals("forge:ingots/lead", gear.getAsJsonObject("key").getAsJsonObject("#").get("tag").getAsString(), "Forge's tag, as the mod wrote it");
        assertEquals("thermal:lead_gear", real.get(id("thermal:parts/lead_gear")).getAsJsonObject().getAsJsonObject("result").get("id").getAsString(),
                "the real map is untouched while the hook runs");

        // what the unifier does: the preferred mod's gear in place of this one (in place), a recipe dropped, a recipe added
        gear.getAsJsonObject("result").addProperty("item", "alltheores:lead_gear");
        view.remove(id("minecraft:gone"));
        view.put(id("lctest:added"), json("{\"type\":\"minecraft:crafting_shapeless\",\"ingredients\":[{\"tag\":\"forge:ingots/lead\"}],"
                + "\"result\":{\"item\":\"alltheores:lead_gear\",\"count\":1}}"));
        LegacyRecipeJson1201.exit(view);

        JsonObject result = real.get(id("thermal:parts/lead_gear")).getAsJsonObject().getAsJsonObject("result");
        assertEquals("alltheores:lead_gear", result.get("id").getAsString(), "the unified result, in 1.21.1's shape");
        assertFalse(result.has("item"));
        assertEquals("c:ingots/lead", real.get(id("thermal:parts/lead_gear")).getAsJsonObject().getAsJsonObject("key").getAsJsonObject("#").get("tag")
                .getAsString());
        assertSame(plain, real.get(id("minecraft:torch_test")), "a recipe the hook left alone keeps its 1.21.1 JSON");
        assertFalse(real.containsKey(id("minecraft:gone")));
        JsonObject added = real.get(id("lctest:added")).getAsJsonObject();
        assertEquals("alltheores:lead_gear", added.getAsJsonObject("result").get("id").getAsString());
        assertEquals("c:ingots/lead", added.getAsJsonArray("ingredients").get(0).getAsJsonObject().get("tag").getAsString());

        LegacyRecipeJson1201.exit(view); // a second return of the same hook changes nothing more
        assertEquals(3, real.size());
    }

    /** The layer's alias puts "item" beside "id" in every result; the hook edits "item", and its edit must win over the "id" left beside it. */
    @Test
    void anAliasedResultKeepsBothKeysAndAnItemEditWins() {
        Map<ResourceLocation, JsonElement> real = new HashMap<>();
        real.put(id("thermal:parts/lead_gear"), json("{\"type\":\"minecraft:crafting_shaped\",\"key\":{\"#\":{\"tag\":\"c:ingots/lead\"}},"
                + "\"pattern\":[\"#\"],\"result\":{\"id\":\"thermal:lead_gear\",\"count\":1,\"item\":\"thermal:lead_gear\"}}"));
        Map<ResourceLocation, JsonElement> view = LegacyRecipeJson1201.enter(real);
        JsonObject result = view.get(id("thermal:parts/lead_gear")).getAsJsonObject().getAsJsonObject("result");
        assertEquals("thermal:lead_gear", result.get("id").getAsString());
        result.addProperty("item", "alltheores:lead_gear");
        LegacyRecipeJson1201.exit(view);
        JsonObject back = real.get(id("thermal:parts/lead_gear")).getAsJsonObject().getAsJsonObject("result");
        assertEquals("alltheores:lead_gear", back.get("id").getAsString());
    }

    /**
     * A 1.20.1 recipe codec reads its result as {"id": ...} (1.20.1's ItemStack.CODEC shape), so a hook handing recipes to their own readers must
     * still find "id"; a hook that edits "id" gets its edit, not the untouched "item" beside it.
     */
    @Test
    void codecReadersFindIdAndAnIdEditWins() {
        Map<ResourceLocation, JsonElement> real = new HashMap<>();
        real.put(id("lctest:rocket"), json("{\"type\":\"lctest:workbench\",\"ingredients\":[{\"item\":\"minecraft:iron_block\"}],"
                + "\"result\":{\"count\":1,\"id\":\"lctest:rocket\"}}"));
        Map<ResourceLocation, JsonElement> view = LegacyRecipeJson1201.enter(real);
        JsonObject result = view.get(id("lctest:rocket")).getAsJsonObject().getAsJsonObject("result");
        assertEquals("lctest:rocket", result.get("id").getAsString());
        assertEquals("lctest:rocket", result.get("item").getAsString());
        result.addProperty("id", "lctest:better_rocket");
        LegacyRecipeJson1201.exit(view);
        JsonObject back = real.get(id("lctest:rocket")).getAsJsonObject().getAsJsonObject("result");
        assertEquals("lctest:better_rocket", back.get("id").getAsString());
        assertFalse(back.has("item"));
    }

    @Test
    void settleKeepsOneKeyAndSharesUntouchedParts() {
        JsonObject original = json("{\"a\":{\"x\":1},\"result\":{\"id\":\"m:a\",\"count\":2}}");
        JsonObject legacy = LegacyRecipeJson1201.toLegacy(original).getAsJsonObject();
        JsonObject settled = LegacyRecipeJson1201.settle(legacy, original).getAsJsonObject();
        assertEquals("m:a", settled.getAsJsonObject("result").get("id").getAsString(), "a stack of the original keeps its 1.21.1 key");
        assertFalse(settled.getAsJsonObject("result").has("item"));
        assertEquals(2, settled.getAsJsonObject("result").get("count").getAsInt());
        assertSame(original.getAsJsonObject("a"), settled.getAsJsonObject("a"));
        assertTrue(original.getAsJsonObject("result").has("id"), "the original tree is not changed");
        assertFalse(original.getAsJsonObject("result").has("item"));
    }

    /** A unifier puts a whole new {"item": ...} result in a codec-read recipe: it goes back under "id", the key the recipe's reader takes. */
    @Test
    void aReplacedResultObjectGoesBackUnderId() {
        Map<ResourceLocation, JsonElement> real = new HashMap<>();
        real.put(id("lctest:plate"), json("{\"type\":\"lctest:compressing\",\"ingredient\":{\"tag\":\"c:ingots/iron\"},"
                + "\"result\":{\"count\":1,\"id\":\"lctest:iron_plate\"}}"));
        Map<ResourceLocation, JsonElement> view = LegacyRecipeJson1201.enter(real);
        view.get(id("lctest:plate")).getAsJsonObject().add("result", json("{\"count\":1,\"item\":\"other:iron_plate\"}"));
        LegacyRecipeJson1201.exit(view);
        JsonObject back = real.get(id("lctest:plate")).getAsJsonObject().getAsJsonObject("result");
        assertEquals("other:iron_plate", back.get("id").getAsString());
        assertFalse(back.has("item"));
        assertEquals(1, back.get("count").getAsInt());
        JsonObject added = LegacyRecipeJson1201.settle(json("{\"result\":{\"item\":\"x:y\"}}"), null).getAsJsonObject();
        assertEquals("x:y", added.getAsJsonObject("result").get("item").getAsString(), "a recipe the hook added stays legacy for the conversion");
    }

    @Test
    void ingredientsKeepTheirItemKeyAndUnmappedTagsStay() {
        JsonObject o = json("{\"ingredients\":[{\"item\":\"minecraft:stick\"},{\"tag\":\"minecraft:planks\"}],\"result\":{\"id\":\"minecraft:torch\","
                + "\"count\":4,\"components\":{}},\"output\":{\"id\":\"x:y\",\"type\":\"z\"}}");
        JsonObject legacy = LegacyRecipeJson1201.toLegacy(o).getAsJsonObject();
        assertEquals("minecraft:stick", legacy.getAsJsonArray("ingredients").get(0).getAsJsonObject().get("item").getAsString());
        assertEquals("minecraft:planks", legacy.getAsJsonArray("ingredients").get(1).getAsJsonObject().get("tag").getAsString());
        assertEquals("minecraft:torch", legacy.getAsJsonObject("result").get("item").getAsString());
        assertTrue(legacy.getAsJsonObject("output").has("id"), "an object with other keys is not an item stack");
        assertSame(o.getAsJsonArray("ingredients"), legacy.getAsJsonArray("ingredients"), "unchanged parts are shared, not copied");
    }
}
