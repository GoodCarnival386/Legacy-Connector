package org.kylebeep.legacyconnector.v1_12_2.bridge;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.init.Biomes;
import legacyconnector.v1_12_2.net.minecraft.world.WorldType;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraft.world.gen.layer.GenLayer;
import legacyconnector.v1_12_2.net.minecraft.world.gen.layer.IntCache;
import legacyconnector.v1_12_2.net.minecraftforge.common.BiomeDictionary;
import legacyconnector.v1_12_2.net.minecraftforge.common.BiomeManager;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.WorldTypeEvent;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import org.kylebeep.legacyconnector.core.worldgen.OldBiomeMap;

/** 1.12.2's biome layers over the modern overworld: {@code GenLayer}'s stack of the default world type with the mods' climate lists and layers. */
final class OldBiomeMap1122 implements OldBiomeMap.Source {
    @Override
    public String version() {
        return "1.12.2";
    }

    /** Two zooms, the biome layer's magnification by 2, then the zooms of the biome size. */
    @Override
    public int cell() {
        return 16 << GenLayer.getModdedBiomeSize(WorldType.DEFAULT, 4);
    }

    @Override
    public List<OldBiomeMap.Drawn> biomes() {
        Set<Biome> placed = new LinkedHashSet<>();
        for (BiomeManager.BiomeType type : BiomeManager.BiomeType.values()) {
            for (BiomeManager.BiomeEntry e : BiomeManager.getBiomes(type)) if (e.biome != null && e.itemWeight > 0) placed.add(e.biome);
        }
        for (var edit : LegacyBiomeClimate1122.edits()) if (onLand(Biome.getBiomeForId(edit.replaced()))) placed.add(Biome.getBiomeForId(edit.biome()));
        // the hills layer's variant of a biome, a mod's one of the game's biomes too
        for (int id = 0; id < 128; id++) {
            Biome variant = Biome.getBiomeForId(id + 128);
            if (variant != null && (id < 40 || placed.contains(Biome.getBiomeForId(id)))) placed.add(variant);
        }
        List<OldBiomeMap.Drawn> out = new ArrayList<>();
        for (Biome b : placed) {
            if (b == null || !BiomeBridge1122.isModBiome(b)) continue;
            float height = Float.NaN, variation = Float.NaN;
            try {
                height = b.getBaseHeight();
                variation = b.getHeightVariation();
            } catch (RuntimeException | LinkageError e) {
                height = Float.NaN; // it lies on the land as it is
            }
            out.add(new OldBiomeMap.Drawn(Biome.getIdForBiome(b), ResourceKey.create(Registries.BIOME, BiomeBridge1122.modernId(b)), relief(b), null, null, height, variation));
        }
        return out;
    }

    @Override
    public List<OldBiomeMap.ClimateList> lists() {
        List<OldBiomeMap.ClimateList> out = new ArrayList<>();
        for (BiomeManager.BiomeType type : BiomeManager.BiomeType.values()) {
            if (type.ordinal() >= OldBiomeMap.ICY) continue; // a mod's own type has no climate of the layers
            int game = 0, swamp = 0;
            var mods = new java.util.HashMap<Integer, Integer>();
            for (BiomeManager.BiomeEntry e : BiomeManager.getBiomes(type)) {
                if (e.biome == null || e.itemWeight <= 0) continue;
                if (e.biome == Biomes.SWAMPLAND) swamp += e.itemWeight;
                if (!BiomeBridge1122.isModBiome(e.biome)) game += e.itemWeight;
                else mods.merge(Biome.getIdForBiome(e.biome), e.itemWeight, Integer::sum);
            }
            out.add(new OldBiomeMap.ClimateList(type.ordinal() + 1, game, swamp, mods));
        }
        return out;
    }

    private static boolean onLand(Biome b) {
        return b != null && b != Biomes.OCEAN && b != Biomes.DEEP_OCEAN && b != Biomes.FROZEN_OCEAN && b != Biomes.MUSHROOM_ISLAND && b != Biomes.MUSHROOM_ISLAND_SHORE
                && b != Biomes.RIVER && b != Biomes.FROZEN_RIVER;
    }

    private static OldBiomeMap.Relief relief(Biome b) {
        if (LegacyBiomeClimate1122.isFlat(b)) return b.getBaseHeight() < 0 ? OldBiomeMap.Relief.LOW : OldBiomeMap.Relief.FLAT;
        try {
            if (b.getBaseHeight() >= 1.0F || BiomeDictionary.hasType(b, BiomeDictionary.Type.MOUNTAIN)) return OldBiomeMap.Relief.HIGH;
        } catch (RuntimeException | LinkageError e) {
            // no tags and no height: as most biomes
        }
        return OldBiomeMap.Relief.ROLLING;
    }

    @Override
    public OldBiomeMap.Layers open(long seed, OldBiomeMap.Cells cells) {
        GenLayer[] own = GenLayer.mcc$stack(seed, WorldType.DEFAULT, null, new Climates(cells), new NoRivers());
        var event = new WorldTypeEvent.InitBiomeGens(WorldType.DEFAULT, seed, own);
        MinecraftForge.TERRAIN_GEN_BUS.post(event);
        GenLayer[] made = event.getNewBiomeGens();
        GenLayer map = made == null || made.length == 0 || made[0] == null ? own[0] : made[0];
        return map::getInts;
    }

    /** The start of the stack: cells of the modern climate, all of them land. */
    private static final class Climates extends GenLayer {
        private final OldBiomeMap.Cells cells;

        Climates(OldBiomeMap.Cells cells) {
            super(3L);
            this.cells = cells;
        }

        @Override
        public int[] getInts(int x, int z, int w, int h) {
            int[] out = IntCache.getIntCache(w * h);
            for (int i = 0; i < w * h; i++) out[i] = cells.climate(x + i % w, z + i / w);
            return out;
        }
    }

    /** No river anywhere: the modern terrain has its own. */
    private static final class NoRivers extends GenLayer {
        NoRivers() {
            super(1L);
        }

        @Override
        public int[] getInts(int x, int z, int w, int h) {
            int[] out = IntCache.getIntCache(w * h);
            java.util.Arrays.fill(out, 0, w * h, -1);
            return out;
        }
    }
}
