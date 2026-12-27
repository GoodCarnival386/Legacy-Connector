package org.kylebeep.legacyconnector.core.worldgen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** An old superflat preset (layers, biome, feature names) in the form of the modern game's superflat settings; the same names in 1.7.10 and 1.12.2. */
public final class FlatSettings {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/WorldTypes");
    /** The old world's height: the old games cut the stack of layers there, the modern one refuses a stack that is too high. */
    private static final int HEIGHT = 256;

    private FlatSettings() {}

    /** One old layer; the modern one is a block without a state, so metadata counts only where it makes another block. */
    public record Layer(BlockState state, int count) {}

    /** The layers from the bottom up. */
    public static JsonArray layers(List<Layer> layers) {
        JsonArray out = new JsonArray();
        int top = 0;
        for (Layer l : layers) {
            int height = Math.max(0, Math.min(HEIGHT - top, l.count()));
            top += height;
            JsonObject layer = new JsonObject();
            layer.addProperty("block", BuiltInRegistries.BLOCK.getKey(l.state().getBlock()).toString());
            layer.addProperty("height", height);
            out.add(layer);
        }
        return out;
    }

    /**
     * The modern settings of the old feature names: structures as an explicit list, "decoration" as the biome's features (dungeons are among them), "lava_lake" as
     * lakes. Two names have no switch of their own and are left out alone rather than bring what was not asked for: the modern lakes are of lava only, so "lake"
     * (water) gives none, and "dungeon" without "decoration" would grow the biome's trees and ores too.
     */
    public static JsonObject json(String biome, JsonArray layers, Collection<String> features) {
        Set<String> structures = new LinkedHashSet<>();
        for (String f : features) {
            switch (f) {
                case "village" -> structures.add("minecraft:villages");
                case "stronghold" -> structures.add("minecraft:strongholds");
                case "mineshaft" -> structures.add("minecraft:mineshafts");
                case "oceanmonument" -> structures.add("minecraft:ocean_monuments");
                case "biome_1" -> structures.addAll(List.of("minecraft:desert_pyramids", "minecraft:jungle_temples", "minecraft:swamp_huts"));
                default -> { }
            }
        }
        JsonObject settings = new JsonObject();
        settings.addProperty("biome", biome);
        settings.add("layers", layers);
        settings.addProperty("features", features.contains("decoration"));
        settings.addProperty("lakes", features.contains("lava_lake"));
        JsonArray list = new JsonArray();
        structures.forEach(list::add);
        settings.add("structure_overrides", list); // left out it would mean every structure
        return settings;
    }

    /** The settings read against a world's registries, null (and a line in the log) when they cannot be. */
    public static FlatLevelGeneratorSettings read(JsonObject json, HolderLookup.Provider registries) {
        return FlatLevelGeneratorSettings.CODEC.parse(registries.createSerializationContext(JsonOps.INSTANCE), json)
                .resultOrPartial(e -> LOG.warn("The superflat preset {} cannot be read, the default one is used: {}", json, e)).orElse(null);
    }
}
