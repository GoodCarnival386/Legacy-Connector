package org.kylepitcock.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

/** Faces that read past their texture show the atlas neighbour; they are kept on their own texture. */
class ModelUvs1122Test {
    private static float[] u(float a, float b) {
        float[] uv = {a, 0, b, 0};
        ModelUvs1122.contain(uv, 0);
        return new float[] {uv[0], uv[2]};
    }

    private static JsonObject model(String faces) {
        return JsonParser.parseString("{\"elements\":[{\"from\":[4,-2,2],\"to\":[5,16,3],\"faces\":" + faces + "}]}").getAsJsonObject();
    }

    private static String uv(JsonObject model, String face) {
        return model.getAsJsonArray("elements").get(0).getAsJsonObject().getAsJsonObject("faces").getAsJsonObject(face).get("uv").toString();
    }

    @Test void theLegOfAnEaselEndsWithItsTexture() {
        JsonObject m = model("{\"north\":{\"texture\":\"#0\",\"uv\":[0,0,1,18]},\"up\":{\"texture\":\"#0\",\"uv\":[0,0,1,1]}}");
        assertTrue(ModelUvs1122.contain(m));
        assertEquals("[0.0,0.0,1.0,16.0]", uv(m, "north"));
        assertEquals("[0,0,1,1]", uv(m, "up"));
    }

    @Test void aFaceWithoutCoordinatesGetsTheOnesOfItsPlaceKeptInside() {
        JsonObject m = model("{\"south\":{\"texture\":\"#0\"}}");
        assertTrue(ModelUvs1122.contain(m));
        assertEquals("[4.0,0.0,5.0,16.0]", uv(m, "south"));
    }

    @Test void rangesMoveByWholeTexturesAndKeepTheirDirection() {
        assertArrayEquals(new float[] {1, 3}, u(17, 19));
        assertArrayEquals(new float[] {3, 1}, u(19, 17));
        assertArrayEquals(new float[] {14, 15}, u(-2, -1));
        assertArrayEquals(new float[] {0, 15}, u(-1, 15));
    }

    @Test void ordinaryModelsAreLeftAlone() {
        assertFalse(ModelUvs1122.contain(model("{\"north\":{\"texture\":\"#0\",\"uv\":[16,0,0,16]}}")));
        assertFalse(ModelUvs1122.contain(JsonParser.parseString("{\"parent\":\"block/cube_all\"}").getAsJsonObject()));
        assertFalse(ModelUvs1122.contain(model("{\"north\":{\"texture\":\"#0\",\"uv\":[\"a+1\",0,0,16]}}")));
    }
}
