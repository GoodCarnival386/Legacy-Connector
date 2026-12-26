package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

/** An item without a model file is drawn from a block state variant: with its submodels and its turn (Applied Energistics' wireless access point). */
class ItemOfVariantParts1122Test {
    private static JsonObject item(String file) {
        return Assets1122.itemModelOfVariant(JsonParser.parseString(file.replace('\'', '"')).getAsJsonObject(), "testmod:thing", "facing=north,state=off");
    }

    @Test
    void submodelsAreDrawnWithTheModelAndAllOfThemTurn() {
        JsonObject model = item("{'forge_marker':1,'defaults':{'model':'minecraft:cube_all','y':180},'variants':{'state':{"
                + "'off':{'submodel':{'light':{'model':'minecraft:cross'}}},'on':{'submodel':{'light':{'model':'minecraft:cube'}}}}}}");
        assertEquals("neoforge:composite", model.get("loader").getAsString());
        assertEquals("minecraft:block/cube_all", model.get("parent").getAsString(), "the poses are the model's");
        JsonObject children = model.getAsJsonObject("children");
        assertEquals(2, children.size());
        for (String part : children.keySet()) assertEquals(180, children.getAsJsonObject(part).get("y").getAsInt(), part);
        assertEquals("minecraft:block/cube_all", children.getAsJsonObject("part0").get("model").getAsString());
        assertEquals("minecraft:block/cross", children.getAsJsonObject("part1").get("model").getAsString());
    }

    @Test
    void aTurnAloneCountsToo() {
        JsonObject model = item("{'forge_marker':1,'defaults':{'model':'minecraft:cube_all'},'variants':{'state':{'off':{'y':90},'on':{}}}}");
        assertEquals(90, model.getAsJsonObject("children").getAsJsonObject("part0").get("y").getAsInt());
    }

    @Test
    void aModelAloneStaysAsItWas() {
        JsonObject model = item("{'forge_marker':1,'defaults':{'model':'minecraft:cube_all'},'variants':{'state':{'off':{},'on':{'y':90}}}}");
        assertEquals("minecraft:block/cube_all", model.get("parent").getAsString());
        assertFalse(model.has("loader"));
    }
}
