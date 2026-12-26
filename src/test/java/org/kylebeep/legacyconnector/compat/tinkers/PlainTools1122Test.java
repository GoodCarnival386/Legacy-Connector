package org.kylebeep.legacyconnector.compat.tinkers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

class PlainTools1122Test {
    private static JsonObject json(String text) {
        return JsonParser.parseString(text.replace('\'', '"')).getAsJsonObject();
    }

    @Test
    void allTexturesInTheOrderOfTheFile() {
        assertEquals(json("{'parent':'minecraft:item/handheld','loader':'neoforge:item_layers','display':{'fixed':{'rotation':[0,0,0]}},"
                        + "'textures':{'layer0':'m:items/k/handle','layer1':'m:items/k/blade','layer2':'m:items/k/blade_broken'}}"),
                PlainTools1122.plain(json("{'textures':{'layer0':'m:items/k/handle','layer1':'m:items/k/blade','broken1':'m:items/k/blade_broken'}}")));
    }

    @Test
    void theFilesOwnPosesStayAndOtherNamesAreSkipped() {
        assertEquals(json("{'parent':'minecraft:item/handheld','loader':'neoforge:item_layers','display':{'fixed':{'rotation':[0,0,0]},'gui':{'scale':[1,1,1]}},"
                        + "'textures':{'layer0':'m:items/g/handle'}}"),
                PlainTools1122.plain(json("{'textures':{'particle':'m:p','layer0':'m:items/g/handle'},'display':{'gui':{'scale':[1,1,1]}}}")));
    }

    @Test
    void nothingToDrawIsNoModel() {
        assertNull(PlainTools1122.plain(json("{}")));
        assertNull(PlainTools1122.plain(json("{'textures':{'particle':'m:p'}}")));
    }
}
