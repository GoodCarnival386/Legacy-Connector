package org.kylebeep.legacyconnector.v1_12_2.bridge;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.init.Biomes;
import legacyconnector.v1_12_2.net.minecraft.world.WorldType;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraft.world.gen.layer.GenLayer;
import legacyconnector.v1_12_2.net.minecraftforge.common.BiomeDictionary;
import legacyconnector.v1_12_2.net.minecraftforge.common.BiomeManager;
import org.kylebeep.legacyconnector.core.worldgen.BiomeAmounts;
import org.kylebeep.legacyconnector.core.worldgen.OldBiomeMap;

/** 1.12.2's side of {@link BiomeAmounts}. Lines: {@code <list>[+...] <weight> <name> <base height> <height variation> [MOUNTAIN]}. */
public final class BiomeAmounts1122 implements BiomeAmounts.Side {
    private final Map<Integer, String> names = new HashMap<>();

    public BiomeAmounts1122(List<String> lines) {
        for (String line : lines) {
            var w = line.trim().split(" +");
            var b = new Biome(new Biome.BiomeProperties(w[2]).setBaseHeight(Float.parseFloat(w[3])).setHeightVariation(Float.parseFloat(w[4]))) {};
            b.setRegistryName(new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("sim", w[2].toLowerCase(java.util.Locale.ROOT)));
            int id = Biome.getIdForBiome(b);
            if (id < 0 || Biome.getBiomeForId(id) != b) throw new IllegalStateException(line + ": id " + id);
            names.put(id, w[2]);
            if (line.endsWith(" MOUNTAIN")) BiomeDictionary.addTypes(b, BiomeDictionary.Type.MOUNTAIN);
            for (String list : w[0].split("\\+")) BiomeManager.addBiome(BiomeManager.BiomeType.valueOf(list), new BiomeManager.BiomeEntry(b, Integer.parseInt(w[1])));
        }
    }

    @Override
    public OldBiomeMap.Source source() {
        return new OldBiomeMap1122();
    }

    @Override
    public OldBiomeMap.Layers original(long seed, boolean rivers) {
        return GenLayer.initializeAllBiomeGenerators(seed, WorldType.DEFAULT, null)[0]::getInts;
    }

    @Override
    public boolean keepsRiversOut(int id) {
        return false;
    }

    @Override
    public boolean ocean(int id) {
        var b = Biome.getBiomeForId(id);
        return b == Biomes.OCEAN || b == Biomes.DEEP_OCEAN || b == Biomes.FROZEN_OCEAN;
    }

    @Override
    public String name(int id) {
        return names.get(id);
    }
}
