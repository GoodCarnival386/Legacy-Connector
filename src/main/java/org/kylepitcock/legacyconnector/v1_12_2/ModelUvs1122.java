package org.kylepitcock.legacyconnector.v1_12_2;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Model faces whose texture coordinates leave the texture (0 to 16): a leg 18 long with {@code "uv": [0, 0, 1, 18]}. The game samples whatever sprite the
 * block atlas has beside it. In the old versions that was a neighbour in the order of their few vanilla textures, often one of the same kind (planks
 * beside planks), so mods never noticed; the modern atlas puts something unrelated there. Such a face keeps to its own texture: the range is moved by
 * whole textures to where it covers the texture most, and what still sticks out is cut off, which stretches the rest of the texture a little.
 */
final class ModelUvs1122 {
    private static final float SLACK = 0.01F; // rounding of model editors

    private ModelUvs1122() {}

    /** Whether a face of the model was changed. */
    static boolean contain(JsonObject model) {
        if (!model.has("elements") || !model.get("elements").isJsonArray()) return false;
        boolean changed = false;
        for (JsonElement e : model.getAsJsonArray("elements")) {
            if (!e.isJsonObject() || !e.getAsJsonObject().has("faces") || !e.getAsJsonObject().get("faces").isJsonObject()) continue;
            JsonObject element = e.getAsJsonObject();
            for (var face : element.getAsJsonObject("faces").entrySet()) {
                if (!face.getValue().isJsonObject()) continue;
                JsonObject f = face.getValue().getAsJsonObject();
                float[] uv = f.has("uv") ? floats(f.get("uv"), 4) : byPosition(face.getKey(), floats(element.get("from"), 3), floats(element.get("to"), 3));
                if (uv == null) continue;
                boolean u = contain(uv, 0), v = contain(uv, 1);
                if (!u && !v) continue;
                JsonArray out = new JsonArray();
                for (float x : uv) out.add(x);
                f.add("uv", out);
                changed = true;
            }
        }
        return changed;
    }

    /** Brings uv[i] and uv[i + 2] (either may be the larger one) into the texture; false when they are inside. */
    static boolean contain(float[] uv, int i) {
        float a = uv[i], b = uv[i + 2], lo = Math.min(a, b), hi = Math.max(a, b);
        if (lo >= -SLACK && hi <= 16.0F + SLACK) return false;
        float shift = 0.0F, best = overlap(lo, hi);
        for (int k = (int) Math.floor(lo / 16.0F); k <= (int) Math.floor(hi / 16.0F); k++) {
            float covered = overlap(lo - 16.0F * k, hi - 16.0F * k);
            if (covered > best + SLACK) {
                best = covered;
                shift = 16.0F * k;
            }
        }
        uv[i] = Math.clamp(a - shift, 0.0F, 16.0F);
        uv[i + 2] = Math.clamp(b - shift, 0.0F, 16.0F);
        return true;
    }

    private static float overlap(float lo, float hi) {
        return Math.min(hi, 16.0F) - Math.max(lo, 0.0F);
    }

    /** The coordinates the game gives a face without "uv" (BlockElement.uvsByFace). */
    private static float[] byPosition(String face, float[] from, float[] to) {
        if (from == null || to == null) return null;
        return switch (face) {
            case "down" -> new float[] {from[0], 16 - to[2], to[0], 16 - from[2]};
            case "up" -> new float[] {from[0], from[2], to[0], to[2]};
            case "north" -> new float[] {16 - to[0], 16 - to[1], 16 - from[0], 16 - from[1]};
            case "south" -> new float[] {from[0], 16 - to[1], to[0], 16 - from[1]};
            case "west" -> new float[] {from[2], 16 - to[1], to[2], 16 - from[1]};
            case "east" -> new float[] {16 - to[2], 16 - to[1], 16 - from[2], 16 - from[1]};
            default -> null;
        };
    }

    private static float[] floats(JsonElement e, int n) {
        if (e == null || !e.isJsonArray() || e.getAsJsonArray().size() != n) return null;
        float[] out = new float[n];
        try {
            for (int i = 0; i < n; i++) out[i] = e.getAsJsonArray().get(i).getAsFloat();
        } catch (RuntimeException x) {
            return null; // an expression of the mod's own model format
        }
        return out;
    }
}
