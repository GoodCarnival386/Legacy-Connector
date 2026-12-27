package org.kylebeep.legacyconnector.v1_7_10.bridge;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import legacyconnector.v1_7_10.net.minecraft.world.WorldType;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import legacyconnector.v1_7_10.net.minecraft.world.gen.layer.GenLayer;
import legacyconnector.v1_7_10.net.minecraft.world.gen.layer.GenLayerShore;
import legacyconnector.v1_7_10.net.minecraft.world.gen.layer.IntCache;
import legacyconnector.v1_7_10.net.minecraftforge.common.BiomeDictionary;
import legacyconnector.v1_7_10.net.minecraftforge.common.BiomeManager;
import legacyconnector.v1_7_10.net.minecraftforge.event.terraingen.TerrainGen;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import org.kylebeep.legacyconnector.core.worldgen.OldBiomeMap;

/** 1.7.10's biome layers over the modern overworld: {@code GenLayer}'s stack of the default world type with the mods' climate lists, hooks and layers. */
final class OldBiomeMap1710 implements OldBiomeMap.Source {
    @Override
    public String version() {
        return "1.7.10";
    }

    /** Two zooms, the biome layer's magnification by 2, then the zooms of the biome size. */
    @Override
    public int cell() {
        return 16 << GenLayer.getModdedBiomeSize(WorldType.DEFAULT, (byte) 4);
    }

    @Override
    public List<OldBiomeMap.Drawn> biomes() {
        Set<BiomeGenBase> placed = new LinkedHashSet<>();
        for (BiomeManager.BiomeType type : BiomeManager.BiomeType.values()) {
            for (BiomeManager.BiomeEntry e : BiomeManager.getBiomes(type)) if (e.biome != null && e.itemWeight > 0) placed.add(e.biome);
        }
        for (int id : LegacyBiomeClimate.special(CoremodSitesGen::specialBiome).keySet()) placed.add(BiomeGenBase.mcc$biomeOrOcean(id));
        for (var edit : LegacyBiomeClimate.edits()) if (onLand(edit.replaced())) placed.add(BiomeGenBase.mcc$biomeOrOcean(edit.biome()));
        // the hills layer's variant of a biome, a mod's one of the game's biomes too
        for (int id = 0; id + 128 < BiomeGenBase.getBiomeGenArray().length; id++) {
            BiomeGenBase variant = BiomeGenBase.getBiomeGenArray()[id + 128];
            if (variant != null && (id < 40 || placed.contains(BiomeGenBase.getBiomeGenArray()[id]))) placed.add(variant);
        }
        List<OldBiomeMap.Drawn> out = new ArrayList<>();
        for (BiomeGenBase b : placed) if (b.mcc$isModBiome()) out.add(new OldBiomeMap.Drawn(b.biomeID, key(b), relief(b), river(b), shore(b), b.rootHeight, b.heightVariation));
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
                if (e.biome == BiomeGenBase.swampland) swamp += e.itemWeight;
                if (!e.biome.mcc$isModBiome()) game += e.itemWeight;
                else mods.merge(e.biome.biomeID, e.itemWeight, Integer::sum);
            }
            out.add(new OldBiomeMap.ClimateList(type.ordinal() + 1, game, swamp, mods));
        }
        return out;
    }

    private static boolean onLand(int id) {
        return id != BiomeGenBase.ocean.biomeID && id != BiomeGenBase.deepOcean.biomeID && id != BiomeGenBase.frozenOcean.biomeID && id != BiomeGenBase.mushroomIsland.biomeID && id != BiomeGenBase.mushroomIslandShore.biomeID
                && id != BiomeGenBase.river.biomeID && id != BiomeGenBase.frozenRiver.biomeID;
    }

    private static ResourceKey<Biome> key(BiomeGenBase b) {
        return ResourceKey.create(Registries.BIOME, b.mcc$modernId());
    }

    private static OldBiomeMap.Relief relief(BiomeGenBase b) {
        if (b.heightVariation <= 0.1F && b.rootHeight >= -0.3F && b.rootHeight <= 0.35F) return b.rootHeight < 0 ? OldBiomeMap.Relief.LOW : OldBiomeMap.Relief.FLAT;
        boolean high = b.rootHeight >= 1.0F;
        try {
            high |= BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.MOUNTAIN);
        } catch (RuntimeException | LinkageError e) {
            // no tags: its height says it
        }
        return high ? OldBiomeMap.Relief.HIGH : OldBiomeMap.Relief.ROLLING;
    }

    /** What a coremod's hook in the river layer makes of a river through this biome: the biome itself where the hook lets no river in. */
    static ResourceKey<Biome> river(BiomeGenBase b) {
        int[] out = {b.biomeID};
        if (!CoremodSitesGen.riverMix(new int[] {b.biomeID}, new int[] {BiomeGenBase.river.biomeID}, out, 0)) return null;
        BiomeGenBase river = BiomeGenBase.mcc$biomeOrOcean(out[0]);
        return river.mcc$isModBiome() ? key(river) : null;
    }

    /** What the shore layer, with a library mod's hook, puts between this biome and the sea. */
    private static ResourceKey<Biome> shore(BiomeGenBase b) {
        BiomeGenBase shore = BiomeGenBase.mcc$biomeOrOcean(GenLayerShore.mcc$at(b.biomeID));
        return shore.mcc$isModBiome() ? key(shore) : null;
    }

    @Override
    public OldBiomeMap.Layers open(long seed, OldBiomeMap.Cells cells) {
        GenLayer[] own = GenLayer.mcc$stack(seed, WorldType.DEFAULT, new Climates(cells), new NoRivers());
        GenLayer map = TerrainGen.getModdedBiomeGenerators(WorldType.DEFAULT, seed, own)[0];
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
