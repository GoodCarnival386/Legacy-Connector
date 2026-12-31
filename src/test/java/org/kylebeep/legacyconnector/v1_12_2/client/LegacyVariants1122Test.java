package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

class LegacyVariants1122Test {
    private static JsonObject json(String text) {
        return JsonParser.parseString(text).getAsJsonObject();
    }

    private static final JsonObject FORGE = json("{'forge_marker':1,'defaults':{'model':'a:b','textures':{'t':'x'}},"
            + "'variants':{'orient':{'n':{},'e':{'y':90}},'lit':{'true':[{'textures':{'u':'y'}}]}}}");

    @Test
    void forgePropertyEntriesAreMergedOverTheDefaults() {
        assertEquals(json("{'model':'a:b','textures':{'t':'x'}}"), LegacyVariants1122.resolve(FORGE, "orient=n"));
        assertEquals(json("{'model':'a:b','textures':{'t':'x','u':'y'},'y':90}"), LegacyVariants1122.resolve(FORGE, "lit=true,orient=e"));
        assertNull(LegacyVariants1122.resolve(FORGE, "orient=up"));
        assertNull(LegacyVariants1122.resolve(FORGE, "base0"));
    }

    @Test
    void theOriginalModelNameGoesWithItsModel() {
        JsonObject file = json("{'forge_marker':1,'defaults':{'model':'a:f_1_','legacyconnector:legacy_model':'a:f(1)'},'variants':{'x':[{}],'y':[{'model':'a:b'}]}}");
        assertEquals("a:f(1)", LegacyVariants1122.resolve(file, "x").get(LegacyVariants1122.LEGACY_MODEL).getAsString());
        assertEquals(json("{'model':'a:b'}"), LegacyVariants1122.resolve(file, "y"));
    }

    @Test
    void writtenOutVariants() {
        JsonObject file = json("{'variants':{'base':{'model':'a:_c.core'},'':{'model':'a:d'}}}");
        assertEquals(json("{'model':'a:_c.core'}"), LegacyVariants1122.resolve(file, "base"));
        assertEquals(json("{'model':'a:d'}"), LegacyVariants1122.resolve(file, "normal"));
        assertNull(LegacyVariants1122.resolve(file, "orient=n"));
    }

    @Test
    void aPropertysKeyMayNameFurtherProperties() {
        JsonObject file = json("{'forge_marker':1,'variants':{'axis':{'x':{'model':'a:p','x':90},'y':{'model':'a:p'}},"
                + "'cut':{'false,wood=oak':{'textures':{'t':'o'}},'true,wood=oak':{'textures':{'t':'c'}},'true,wood=fir':{'textures':{'t':'f'}}}}}");
        assertEquals(json("{'model':'a:p','x':90,'textures':{'t':'c'}}"), LegacyVariants1122.resolve(file, "axis=x,cut=true,wood=oak"));
        assertEquals(json("{'model':'a:p','textures':{'t':'o'}}"), LegacyVariants1122.resolve(file, "axis=y,cut=false,wood=oak"));
        assertEquals(json("{'model':'a:p'}"), LegacyVariants1122.resolve(file, "axis=y,cut=false,wood=fir"));
    }

    @Test
    void theModsLoaderIsAskedForTheNameTheModWrote() {
        assertEquals("a:_t.main(0)", LegacyVariants1122.writtenModel(json("{'model':'a:_t.main_0_','legacyconnector:legacy_model':'a:_t.main(0)'}")));
        assertEquals("a:b", LegacyVariants1122.writtenModel(json("{'model':'a:b'}")));
        assertNull(LegacyVariants1122.writtenModel(json("{'textures':{}}")));
    }
}
