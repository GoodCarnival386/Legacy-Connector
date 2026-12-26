package org.kylebeep.legacyconnector.compat.tinkers;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.ModelLoader;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.ModelLoaderRegistry;
import org.kylebeep.legacyconnector.core.pack.ModAssetIndex;
import org.kylebeep.legacyconnector.v1_12_2.bridge.ItemBridge1122;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Compat label, keyed by mod id {@code tconstruct}: the models of tools that 1.12.2 add-ons bring, while a native foundry stands in for the original
 * and its own model loader is not there. Such a file ({@code models/item/tools/<name>.tcon.json}) names textures only, so the game made an empty
 * model of it and the tool was invisible. The original draws a tool without parts as all textures of the file above each other, in the file's order
 * and in the pose of a held tool ({@code ToolModel.bake}: an {@code ItemLayerModel} of them, state {@code DEFAULT_TOOL_STATE}); the same is written here.
 */
public final class PlainTools1122 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/PlainTools");
    private static final String SUFFIX = ".tcon";

    private PlainTools1122() {}

    /** Adds a model to {@code out} for every such tool that no loader draws. */
    public static void contribute(Map<String, Supplier<byte[]>> out) {
        Set<ResourceLocation> models = new LinkedHashSet<>();
        for (var item : ItemBridge1122.modItems()) {
            ResourceLocation base = ModelLoader.mcc$model(item, 0);
            if (base != null) models.add(base);
            models.addAll(ModelLoader.mcc$stackModels(item));
        }
        for (ResourceLocation model : models) {
            if (!model.getPath().endsWith(SUFFIX)) continue;
            String path = "models/item/" + model.getPath();
            if (ModelLoaderRegistry.mcc$loaderFor(new ResourceLocation(model.getNamespace(), path)) != null) continue;
            String file = "assets/" + model.getNamespace() + "/" + path + ".json";
            try (var in = ModAssetIndex.open(file, Thread.currentThread().getContextClassLoader())) {
                if (in == null) continue;
                JsonObject plain = plain(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
                if (plain == null) continue;
                byte[] bytes = plain.toString().getBytes(StandardCharsets.UTF_8);
                out.put(file, () -> bytes);
            } catch (java.io.IOException | RuntimeException e) {
                LOG.warn("No model for the tool {}: {}", model, e.toString());
            }
        }
    }

    /** The flat item model of a tool file's textures, or null when it has none. */
    static JsonObject plain(JsonObject tool) {
        if (!tool.has("textures") || !tool.get("textures").isJsonObject()) return null;
        JsonObject layers = new JsonObject();
        for (Map.Entry<String, JsonElement> texture : tool.getAsJsonObject("textures").entrySet()) {
            // the original skips an entry of another name
            if (!numbered(texture.getKey(), "layer") && !numbered(texture.getKey(), "broken")) continue;
            layers.add("layer" + layers.size(), texture.getValue());
        }
        if (layers.isEmpty()) return null;
        JsonObject model = new JsonObject();
        model.addProperty("parent", "minecraft:item/handheld");
        model.addProperty("loader", "neoforge:item_layers"); // the game's own flat model stops at five layers
        // the original's poses are those of a held tool, without one for an item frame: the picture is seen from behind there
        JsonObject display = JsonParser.parseString("{\"fixed\":{\"rotation\":[0,0,0]}}").getAsJsonObject();
        if (tool.has("display") && tool.get("display").isJsonObject()) tool.getAsJsonObject("display").entrySet().forEach(pose -> display.add(pose.getKey(), pose.getValue()));
        model.add("display", display);
        model.add("textures", layers);
        return model;
    }

    private static boolean numbered(String key, String prefix) {
        return key.startsWith(prefix) && key.length() > prefix.length() && key.substring(prefix.length()).chars().allMatch(Character::isDigit);
    }
}
