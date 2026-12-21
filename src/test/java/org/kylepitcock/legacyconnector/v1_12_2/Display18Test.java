package org.kylepitcock.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

/** 1.8 model camera transforms in the 1.9+ form (Assets1122.convertDisplay18). */
class Display18Test {
    private static double[] arr(JsonObject o, String key) {
        var a = o.getAsJsonArray(key);
        return new double[] {a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()};
    }

    private static double[][] rot(char axis, double degrees) {
        double c = Math.cos(Math.toRadians(degrees)), s = Math.sin(Math.toRadians(degrees));
        return switch (axis) {
            case 'x' -> new double[][] {{1, 0, 0}, {0, c, -s}, {0, s, c}};
            case 'y' -> new double[][] {{c, 0, s}, {0, 1, 0}, {-s, 0, c}};
            default -> new double[][] {{c, -s, 0}, {s, c, 0}, {0, 0, 1}};
        };
    }

    private static double[][] mul(double[][] a, double[][] b) {
        double[][] r = new double[3][3];
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) for (int k = 0; k < 3; k++) r[i][j] += a[i][k] * b[k][j];
        return r;
    }

    /** The matrix the model's transform turns by (x, then y, then z as angles). */
    private static double[][] matrix(double[] r) {
        return mul(mul(rot('x', r[0]), rot('y', r[1])), rot('z', r[2]));
    }

    private static void assertMatrix(double[][] expected, double[] angles) {
        double[][] m = matrix(angles);
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) assertEquals(expected[i][j], m[i][j], 0.001);
    }

    @Test void identityGuiBecomesTheBase() {
        JsonObject gui = JsonParser.parseString("{\"rotation\":[0,0,0],\"translation\":[0,0,0],\"scale\":[1,1,1]}").getAsJsonObject();
        JsonObject out = Assets1122.guiTransform18(gui);
        assertMatrix(mul(rot('x', 30), rot('y', 225)), arr(out, "rotation"));
        assertArrayEquals(new double[] {0.625, 0.625, 0.625}, arr(out, "scale"), 0.001);
    }

    @Test void guiYawComposesWithTheBase() {
        // a turn of the model about y under the base is a turn of the whole about the same screen axis: x stays 30 only when the yaw is 0
        JsonObject gui = JsonParser.parseString("{\"rotation\":[0,-90,0],\"translation\":[0,1,0],\"scale\":[1.4,1.4,1.4]}").getAsJsonObject();
        JsonObject out = Assets1122.guiTransform18(gui);
        assertEquals(0.875, arr(out, "scale")[0], 0.001);
        assertMatrix(mul(mul(rot('x', 30), rot('y', 225)), rot('y', -90)), arr(out, "rotation"));
    }

    @Test void thirdpersonIsCopiedToBothHandsAndElementsWithoutGuiGetTheBase() {
        JsonObject model = JsonParser.parseString("{\"elements\":[],\"display\":{\"thirdperson\":{\"scale\":[0.375,0.375,0.375]}}}").getAsJsonObject();
        assertTrue(Assets1122.convertDisplay18(model, true));
        var display = model.getAsJsonObject("display");
        assertTrue(display.has("thirdperson_righthand"));
        assertTrue(display.has("thirdperson_lefthand"));
        assertArrayEquals(new double[] {30, 225, 0}, arr(display.getAsJsonObject("gui"), "rotation"), 0.01);
    }

    @Test void flatItemsAreLeftAlone() {
        JsonObject model = JsonParser.parseString("{\"parent\":\"builtin/generated\",\"display\":{\"gui\":{\"scale\":[2,2,2]}}}").getAsJsonObject();
        assertFalse(Assets1122.convertDisplay18(model, true));
        assertEquals(2, arr(model.getAsJsonObject("display").getAsJsonObject("gui"), "scale")[0], 0.0001);
    }

    /** An item model of Subway 2.0 (1.8): vanilla's item/generated hand transforms, which 1.9+ names with the same numbers turned. */
    @Test void handTransformsOfAGeneratedItemBecomeVanillasModernOnes() {
        JsonObject model = JsonParser.parseString("{\"parent\":\"builtin/generated\",\"textures\":{\"layer0\":\"subway:items/subhalf\"},\"display\":{"
                + "\"thirdperson\":{\"rotation\":[-90,0,0],\"translation\":[0,1,-3],\"scale\":[0.55,0.55,0.55]},"
                + "\"firstperson\":{\"rotation\":[0,-135,25],\"translation\":[0,4,2],\"scale\":[1.7,1.7,1.7]}}}").getAsJsonObject();
        assertTrue(Assets1122.convertDisplay18(model, true));
        var display = model.getAsJsonObject("display");
        var third = display.getAsJsonObject("thirdperson_righthand");
        assertMatrix(mul(mul(rot('x', 0), rot('y', 0)), rot('z', 0)), arr(third, "rotation"));
        assertArrayEquals(new double[] {0, 3, 1}, arr(third, "translation"), 0.001);
        assertArrayEquals(new double[] {0.55, 0.55, 0.55}, arr(third, "scale"), 0.001);
        var first = display.getAsJsonObject("firstperson_righthand");
        assertMatrix(mul(rot('y', -90), rot('z', 25)), arr(first, "rotation"));
        assertArrayEquals(new double[] {1.131, 3.2, 1.131}, arr(first, "translation"), 0.001);
        assertArrayEquals(new double[] {0.68, 0.68, 0.68}, arr(first, "scale"), 0.001);
        assertTrue(display.has("firstperson_lefthand"));
    }
}
