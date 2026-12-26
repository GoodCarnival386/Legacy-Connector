package org.kylebeep.legacyconnector.v1_12_2.bridge;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraft.world.gen.FlatGeneratorInfo;
import legacyconnector.v1_12_2.net.minecraft.world.gen.FlatLayerInfo;
import org.kylebeep.legacyconnector.core.worldgen.FlatSettings;

/** A 1.12.2 superflat preset string as the modern superflat settings. */
public final class FlatWorld1122 {
    private FlatWorld1122() {}

    /** The settings of a new superflat world with these generator options; the default preset for options that cannot be read. */
    public static JsonObject settings(String options) {
        FlatGeneratorInfo info = FlatGeneratorInfo.createFlatGeneratorFromString(options);
        List<FlatSettings.Layer> layers = new ArrayList<>();
        for (FlatLayerInfo l : info.getFlatLayers()) layers.add(new FlatSettings.Layer(StatesBridge1122.toModern(l.getLayerMaterial()), l.getLayerCount()));
        var features = info.getWorldFeatures().keySet();
        JsonObject out = FlatSettings.json(BiomeBridge1122.modernId(Biome.getBiomeForId(info.getBiome())).toString(), FlatSettings.layers(layers), features);
        // the scattered features of 1.12.2 have the igloo too
        if (features.contains("biome_1")) out.getAsJsonArray("structure_overrides").add("minecraft:igloos");
        return out;
    }
}
