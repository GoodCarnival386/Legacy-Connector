package org.kylebeep.legacyconnector.v1_16_5.newbiome;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.kylebeep.legacyconnector.core.worldgen.BiomeVariants;
import org.kylebeep.legacyconnector.core.worldgen.OldBiomeMap;
import org.kylebeep.legacyconnector.v1_16_5.migrate.BiomeManager1165;
import org.kylebeep.legacyconnector.v1_16_5.migrate.BiomeManager1165.BiomeEntry;
import org.kylebeep.legacyconnector.v1_16_5.migrate.BiomeManager1165.BiomeType;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.area.LazyArea;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.context.Context;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.layer.BiomeInitLayer;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.layer.Layers;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.layer.traits.AreaTransformer0;
import org.kylebeep.legacyconnector.v1_16_5.world.BiomeTerrain1165;

/**
 * 1.16's biome layers over the modern overworld: {@link Layers}' stack of the default world type with the mods' climate lists and their hooks. The mods made
 * for 1.13.2 to 1.15.2 share it, their layers are the same.
 */
public final class OldBiomeMap1165 implements OldBiomeMap.Source {
    /** The default world type's. */
    private static final int BIOME_SIZE = 4;
    private static final BiomeType[] CLIMATES = {null, BiomeType.DESERT, BiomeType.WARM, BiomeType.COOL, BiomeType.ICY};

    private static boolean installed;

    /** What the layers have in the running server's world. */
    private record Known(MinecraftServer server, List<OldBiomeMap.Drawn> biomes, Set<ResourceKey<Biome>> keys) {}

    private static volatile Known known;

    static {
        org.kylebeep.legacyconnector.core.WorldStateReset.onServerStopped(() -> known = null);
    }

    OldBiomeMap1165() {}

    /** With the first biome a mod puts on a climate list. */
    public static synchronized void install() {
        if (installed) return;
        installed = true;
        OldBiomeMap.add(new OldBiomeMap1165());
    }

    /** Whether the running server's overworld has this map. */
    static boolean laid() {
        return known != null && OldBiomeMap.active();
    }

    /** Whether the map of the running server's overworld places a biome. */
    static boolean has(ResourceKey<Biome> biome) {
        Known k = known;
        return k != null && k.keys.contains(biome) && OldBiomeMap.active();
    }

    @Override
    public String version() {
        return "1.16.5";
    }

    /** Two zooms, the biome layer's two, then those of the biome size. */
    @Override
    public int cell() {
        return 16 << BIOME_SIZE;
    }

    /** Before there is a server the biomes on the lists alone: the mods' hooks read what a server's registries have. */
    @Override
    public List<OldBiomeMap.Drawn> biomes() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return listed().stream().map(b -> new OldBiomeMap.Drawn(-1, b, OldBiomeMap.Relief.ROLLING, null)).toList();
        Known k = known;
        if (k == null || k.server != server) {
            Registry<Biome> registry = server.registryAccess().registryOrThrow(Registries.BIOME);
            List<OldBiomeMap.Drawn> made = drawn(registry::containsKey);
            Set<ResourceKey<Biome>> keys = new java.util.HashSet<>();
            for (OldBiomeMap.Drawn d : made) keys.add(d.biome());
            known = k = new Known(server, made, keys);
        }
        return k.biomes;
    }

    private static Set<ResourceKey<Biome>> listed() {
        Set<ResourceKey<Biome>> out = new LinkedHashSet<>();
        for (int climate = OldBiomeMap.HOT; climate <= OldBiomeMap.ICY; climate++) {
            for (BiomeEntry e : BiomeManager1165.getBiomes(CLIMATES[climate])) if (e.getWeight() > 0 && mods(e.getKey())) out.add(e.getKey());
        }
        return out;
    }

    private static boolean mods(ResourceKey<Biome> biome) {
        return biome != null && biome.isFor(Registries.BIOME) && !biome.location().getNamespace().equals("minecraft");
    }

    /** The mods' biomes of the stack: those on the lists, and what the hooks make of them and of the game's own. */
    static List<OldBiomeMap.Drawn> drawn(java.util.function.Predicate<ResourceKey<Biome>> exists) {
        var hooks = new LayerVariants1165(true);
        Set<ResourceKey<Biome>> placed = listed();
        placed.removeIf(b -> !exists.test(b));
        if (hooks.hooked()) {
            Set<ResourceKey<Biome>> land = new LinkedHashSet<>(placed);
            for (int id : Layers.landIds()) {
                ResourceKey<Biome> own = LegacyBiomeIds1165.key(id);
                if (own != null && exists.test(own)) land.add(own);
            }
            for (ResourceKey<Biome> made : BiomeVariants.reached(hooks, land, exists)) if (mods(made)) placed.add(made);
        }
        List<OldBiomeMap.Drawn> out = new ArrayList<>();
        for (ResourceKey<Biome> b : placed) {
            String id = b.location().toString();
            out.add(new OldBiomeMap.Drawn(LegacyBiomeIds1165.id(b.location()), b, relief(b), most(hooks.river(b)), most(hooks.beside(b, Biomes.OCEAN, b, b, b)),
                    BiomeTerrain1165.depth(id), BiomeTerrain1165.scale(id)));
        }
        return List.copyOf(out);
    }

    /** The mod's biome the hooks make there most often, null for the game's own river or beach. */
    private static ResourceKey<Biome> most(List<BiomeVariants.Variant> answers) {
        double rest = 1;
        BiomeVariants.Variant best = null;
        for (BiomeVariants.Variant v : answers) {
            if (!mods(v.biome())) continue;
            rest -= v.chance();
            if (best == null || v.chance() > best.chance()) best = v;
        }
        return best == null || rest > best.chance() ? null : best.biome();
    }

    /** By the numbers 1.12.2's biomes go by. */
    private static OldBiomeMap.Relief relief(ResourceKey<Biome> biome) {
        String id = biome.location().toString();
        float depth = BiomeTerrain1165.depth(id), scale = BiomeTerrain1165.scale(id);
        if (scale <= 0.1F && depth >= -0.3F && depth <= 0.35F) return depth < 0 ? OldBiomeMap.Relief.LOW : OldBiomeMap.Relief.FLAT;
        Object category = BiomeTerrain1165.categoryOf(biome.location());
        return depth >= 1.0F || category instanceof Enum<?> e && e.name().equals("EXTREME_HILLS") ? OldBiomeMap.Relief.HIGH : OldBiomeMap.Relief.ROLLING;
    }

    @Override
    public List<OldBiomeMap.ClimateList> lists() {
        List<OldBiomeMap.ClimateList> out = new ArrayList<>();
        for (int climate = OldBiomeMap.HOT; climate <= OldBiomeMap.ICY; climate++) {
            BiomeType type = CLIMATES[climate];
            int game = BiomeInitLayer.gameWeight(type);
            Map<Integer, Integer> mods = new HashMap<>();
            for (BiomeEntry e : BiomeManager1165.getBiomes(type)) {
                if (e.getKey() == null || e.getWeight() <= 0) continue;
                if (mods(e.getKey())) mods.merge(LegacyBiomeIds1165.id(e.getKey().location()), e.getWeight(), Integer::sum);
                else game += e.getWeight();
            }
            out.add(new OldBiomeMap.ClimateList(climate, game, BiomeInitLayer.swampWeight(type), mods));
        }
        return out;
    }

    @Override
    public OldBiomeMap.Layers open(long seed, OldBiomeMap.Cells cells) {
        LazyArea map = Layers.getLandLayer(seed, BIOME_SIZE, new AreaTransformer0() {
            @Override
            public int applyPixel(Context context, int x, int z) {
                return cells.climate(x, z);
            }
        });
        return (x, z, width, depth) -> {
            int[] out = new int[width * depth];
            for (int i = 0; i < out.length; i++) out[i] = map.get(x + i % width, z + i / width);
            return out;
        };
    }
}
