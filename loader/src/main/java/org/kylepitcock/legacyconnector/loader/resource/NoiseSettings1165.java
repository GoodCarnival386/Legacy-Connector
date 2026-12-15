package org.kylepitcock.legacyconnector.loader.resource;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * An approximate 1.21 {@code noise_settings} for one written for 1.16 or 1.17. 1.18 replaced the 1.16 noise configuration (3D noise sampling, a density
 * gradient, top and bottom slides, surface builders per biome) with a noise router of density functions and a surface rule per dimension. There is no
 * exact translation: this builds a router from the old values on vanilla density functions, so the terrain looks like the original (same shape, slides,
 * floating islands) without matching it block for block. The converter counts it as an approximation ({@code noise_settings_approximated}), not as a
 * translation.
 *
 * <ul>
 *   <li>3D noise: {@code old_blended_noise} (1.16's blended noise; 1.18 kept it for the End) with the old {@code sampling}, times 128 because
 *       {@code BlendedNoise} divides 1.16's value by 128.</li>
 *   <li>Density gradient: 1.16 added {@code (1 - 2y/height) * density_factor + density_offset} (without the biome's depth and scale, which no longer
 *       exist): a clamped gradient over the dimension's height.</li>
 *   <li>{@code island_noise_override}: vanilla's {@code end_islands}, on the same scale.</li>
 *   <li>Slides: 1.16 blended towards {@code target} over {@code size} noise cells, {@code offset} cells from the top or bottom; here a lerp on a
 *       clamped gradient over the same blocks.</li>
 *   <li>Surface: bedrock as 1.16 placed it from {@code bedrock_floor_position}/{@code bedrock_roof_position} (negative: none), and, where the
 *       default block is stone, grass over dirt above the sea (1.16's default surface builder); other biome surfaces are lost.</li>
 *   <li>Lost: the {@code structures} block (structure spacing is per structure set since 1.18), {@code amplified}, simplex surface noise, the
 *       random density offset; no aquifers or ore veins (1.16 had none).</li>
 * </ul>
 */
final class NoiseSettings1165 {
    private NoiseSettings1165() {}

    /** True for a 1.16/1.17 noise settings object: a noise configuration and no noise router. */
    static boolean isOld(JsonObject o) {
        if (o.has("noise_router") || !(o.get("noise") instanceof JsonObject noise)) return false;
        return noise.has("sampling") || noise.has("top_slide") || noise.has("bottom_slide") || noise.has("density_factor");
    }

    static JsonObject approximate(JsonObject old) {
        JsonObject noise = old.getAsJsonObject("noise");
        int minY = floor16(intOf(noise, "min_y", 0));
        int height = Math.max(16, floor16(intOf(noise, "height", 256)));
        int sizeH = clamp(intOf(noise, "size_horizontal", 1), 1, 4);
        int sizeV = clamp(intOf(noise, "size_vertical", 2), 1, 4);
        int cell = sizeV * 4;

        JsonObject out = new JsonObject();
        out.addProperty("sea_level", intOf(old, "sea_level", 63));
        out.addProperty("disable_mob_generation", old.has("disable_mob_generation") && old.get("disable_mob_generation").getAsBoolean());
        out.addProperty("aquifers_enabled", false);
        out.addProperty("ore_veins_enabled", false);
        out.addProperty("legacy_random_source", true);
        out.add("default_block", old.has("default_block") ? old.get("default_block") : block("minecraft:stone"));
        out.add("default_fluid", old.has("default_fluid") ? old.get("default_fluid") : block("minecraft:water"));
        JsonObject shape = new JsonObject();
        shape.addProperty("min_y", minY);
        shape.addProperty("height", height);
        shape.addProperty("size_horizontal", sizeH);
        shape.addProperty("size_vertical", sizeV);
        out.add("noise", shape);

        // the density gradient alone (initial density: where the surface roughly is), then with the 3D noise (final density)
        double factor = doubleOf(noise, "density_factor", 1.0);
        double offset = doubleOf(noise, "density_offset", -0.46875);
        JsonElement gradient = gradient(minY, minY + height, factor + offset, -factor + offset);
        JsonObject sampling = noise.get("sampling") instanceof JsonObject s ? s : new JsonObject();
        JsonObject blended = new JsonObject();
        blended.addProperty("type", "minecraft:old_blended_noise");
        blended.addProperty("xz_scale", clampD(doubleOf(sampling, "xz_scale", 1.0), 0.001, 1000));
        blended.addProperty("y_scale", clampD(doubleOf(sampling, "y_scale", 1.0), 0.001, 1000));
        blended.addProperty("xz_factor", clampD(doubleOf(sampling, "xz_factor", 80.0), 0.001, 1000));
        blended.addProperty("y_factor", clampD(doubleOf(sampling, "y_factor", 160.0), 0.001, 1000));
        blended.addProperty("smear_scale_multiplier", 8.0);
        JsonElement density = add(mul(blended, 128.0), gradient);
        if (noise.has("island_noise_override") && noise.get("island_noise_override").getAsBoolean()) {
            JsonObject islands = new JsonObject();
            islands.addProperty("type", "minecraft:end_islands");
            density = add(mul(blended, 128.0), mul(islands, 128.0));
        }
        int top = minY + height;
        density = slide(density, noise.get("top_slide"), top, cell, true);
        density = slide(density, noise.get("bottom_slide"), minY, cell, false);
        JsonElement initial = slide(slide(gradient, noise.get("top_slide"), top, cell, true), noise.get("bottom_slide"), minY, cell, false);

        JsonObject router = new JsonObject();
        for (String k : new String[] {"barrier", "fluid_level_floodedness", "fluid_level_spread", "lava", "temperature", "vegetation", "continents",
                "erosion", "depth", "ridges", "vein_toggle", "vein_ridged", "vein_gap"}) {
            router.addProperty(k, 0.0);
        }
        router.add("initial_density_without_jaggedness", initial);
        JsonObject interpolated = new JsonObject();
        interpolated.addProperty("type", "minecraft:interpolated");
        interpolated.add("argument", density);
        router.add("final_density", interpolated);
        out.add("noise_router", router);
        out.add("spawn_target", new JsonArray());
        out.add("surface_rule", surfaceRule(old, out.getAsJsonObject("default_block")));
        return out;
    }

    /** 1.16 slide: towards {@code target} over {@code size} cells, starting {@code offset} cells from the edge ({@code edge} is its y). */
    private static JsonElement slide(JsonElement density, JsonElement slideJson, int edge, int cell, boolean top) {
        if (!(slideJson instanceof JsonObject s)) return density;
        int size = intOf(s, "size", 0);
        if (size <= 0) return density;
        double target = doubleOf(s, "target", 0);
        int off = intOf(s, "offset", 0);
        // t = 1 away from the edge (the density stays), 0 at the edge's end of the slide (the target)
        JsonElement t = top
                ? gradient(edge - (off + size) * cell, edge - off * cell, 1.0, 0.0)
                : gradient(edge + off * cell, edge + (off + size) * cell, 0.0, 1.0);
        // target + t * (density - target)
        return add(constant(target), mul2(t, add(density, constant(-target))));
    }

    private static JsonObject surfaceRule(JsonObject old, JsonObject defaultBlock) {
        JsonArray rules = new JsonArray();
        int floor = intOf(old, "bedrock_floor_position", 0);
        int roof = intOf(old, "bedrock_roof_position", -10);
        if (roof >= 0) {
            JsonObject gradient = verticalGradient("minecraft:bedrock_roof", anchor("below_top", roof + 5), anchor("below_top", roof));
            JsonObject not = new JsonObject();
            not.addProperty("type", "minecraft:not");
            not.add("invert", gradient);
            rules.add(condition(not, blockRule("minecraft:bedrock")));
        }
        if (floor >= 0) {
            rules.add(condition(verticalGradient("minecraft:bedrock_floor", anchor("above_bottom", floor), anchor("above_bottom", floor + 5)),
                    blockRule("minecraft:bedrock")));
        }
        if (defaultBlock != null && defaultBlock.has("Name") && "minecraft:stone".equals(defaultBlock.get("Name").getAsString())) {
            JsonObject onFloor = stoneDepth(0, false);
            JsonObject aboveWater = new JsonObject();
            aboveWater.addProperty("type", "minecraft:water");
            aboveWater.addProperty("offset", -1);
            aboveWater.addProperty("surface_depth_multiplier", 0);
            aboveWater.addProperty("add_stone_depth", false);
            rules.add(condition(onFloor, condition(aboveWater, blockRule("minecraft:grass_block"))));
            rules.add(condition(stoneDepth(0, true), blockRule("minecraft:dirt")));
        }
        JsonObject sequence = new JsonObject();
        sequence.addProperty("type", "minecraft:sequence");
        sequence.add("sequence", rules);
        return sequence;
    }

    private static JsonObject stoneDepth(int offset, boolean addSurfaceDepth) {
        JsonObject o = new JsonObject();
        o.addProperty("type", "minecraft:stone_depth");
        o.addProperty("offset", offset);
        o.addProperty("add_surface_depth", addSurfaceDepth);
        o.addProperty("secondary_depth_range", 0);
        o.addProperty("surface_type", "floor");
        return o;
    }

    private static JsonObject verticalGradient(String name, JsonObject trueAtAndBelow, JsonObject falseAtAndAbove) {
        JsonObject o = new JsonObject();
        o.addProperty("type", "minecraft:vertical_gradient");
        o.addProperty("random_name", name);
        o.add("true_at_and_below", trueAtAndBelow);
        o.add("false_at_and_above", falseAtAndAbove);
        return o;
    }

    private static JsonObject anchor(String kind, int value) {
        JsonObject o = new JsonObject();
        o.addProperty(kind, value);
        return o;
    }

    private static JsonObject condition(JsonObject ifTrue, JsonObject then) {
        JsonObject o = new JsonObject();
        o.addProperty("type", "minecraft:condition");
        o.add("if_true", ifTrue);
        o.add("then_run", then);
        return o;
    }

    private static JsonObject blockRule(String id) {
        JsonObject o = new JsonObject();
        o.addProperty("type", "minecraft:block");
        o.add("result_state", block(id));
        return o;
    }

    private static JsonObject block(String id) {
        JsonObject o = new JsonObject();
        o.addProperty("Name", id);
        return o;
    }

    private static JsonObject gradient(int fromY, int toY, double fromValue, double toValue) {
        if (toY <= fromY) toY = fromY + 1;
        JsonObject o = new JsonObject();
        o.addProperty("type", "minecraft:y_clamped_gradient");
        o.addProperty("from_y", clamp(fromY, -4064, 4062));
        o.addProperty("to_y", clamp(toY, -4063, 4063));
        o.addProperty("from_value", clampD(fromValue, -1000000, 1000000));
        o.addProperty("to_value", clampD(toValue, -1000000, 1000000));
        return o;
    }

    private static JsonElement constant(double v) {
        JsonObject o = new JsonObject();
        o.addProperty("type", "minecraft:constant");
        o.addProperty("argument", clampD(v, -1000000, 1000000));
        return o;
    }

    private static JsonObject add(JsonElement a, JsonElement b) {
        return binary("minecraft:add", a, b);
    }

    private static JsonObject mul(JsonElement a, double factor) {
        return binary("minecraft:mul", a, constant(factor));
    }

    private static JsonObject mul2(JsonElement a, JsonElement b) {
        return binary("minecraft:mul", a, b);
    }

    private static JsonObject binary(String type, JsonElement a, JsonElement b) {
        JsonObject o = new JsonObject();
        o.addProperty("type", type);
        o.add("argument1", a);
        o.add("argument2", b);
        return o;
    }

    private static int floor16(int v) {
        return Math.floorDiv(v, 16) * 16;
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static double clampD(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static int intOf(JsonObject o, String key, int fallback) {
        try {
            return o.has(key) ? o.get(key).getAsInt() : fallback;
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static double doubleOf(JsonObject o, String key, double fallback) {
        try {
            return o.has(key) ? o.get(key).getAsDouble() : fallback;
        } catch (RuntimeException e) {
            return fallback;
        }
    }
}
