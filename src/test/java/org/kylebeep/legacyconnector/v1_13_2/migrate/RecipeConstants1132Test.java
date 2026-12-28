package org.kylebeep.legacyconnector.v1_13_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class RecipeConstants1132Test {
    private static final Map<ResourceLocation, JsonElement> FILES = new LinkedHashMap<>();

    private static String read(String recipe) {
        FILES.put(ResourceLocation.parse("own:_constants"), JsonParser.parseString("[{'name':'dust','tag':'c:dusts/redstone'},{},{'tag':'c:x'},"
                + "{'name':'grenade','item':{'item':'own:grenade','nbt':{'size':3}}},{'name':'own:doors','items':[{'item':'a:one'},{'item':'a:two'}]}]"));
        ResourceLocation id = ResourceLocation.parse("other:recipe");
        FILES.put(id, JsonParser.parseString(recipe));
        RecipeConstants1132.fillIn(FILES);
        return FILES.get(id).toString().replace('"', '\'');
    }

    @Test
    void anIngredientNamedInTheConstantsIsWhatItStandsFor() {
        assertEquals("{'key':{'D':{'tag':'c:dusts/redstone'},'G':{'item':'own:grenade'}}}", read("{'key':{'D':{'constant':'own:dust'},'G':{'constant':'own:grenade'}}}"));
        assertEquals("{'key':{'D':[{'item':'a:one'},{'item':'a:two'}]}}", read("{'key':{'D':{'constant':'own:doors'}}}"));
    }

    /** The list of a shapeless recipe holds one ingredient per place: a constant for several items stays one of them. */
    @Test
    void aShapelessRecipeKeepsItsNumberOfIngredients() {
        assertEquals("{'ingredients':[[{'item':'a:one'},{'item':'a:two'}],{'item':'own:grenade'}]}",
                read("{'ingredients':[{'constant':'own:doors'},{'constant':'own:grenade'}]}"));
    }

    @Test
    void whatIsNoConstantStaysAsItIs() {
        String same = "{'key':{'D':{'constant':'own:unknown'},'E':{'item':'a:b','constant':'own:dust'}},'constant':'own:dust'}";
        assertEquals(same, read(same));
    }
}
