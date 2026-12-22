package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.carver.ConfiguredWorldCarver;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.kylepitcock.legacyconnector.v1_17_1.world.DecoratedFeature1171;
import org.kylepitcock.legacyconnector.v1_17_1.world.structure.ConfiguredStructureFeature1171;
import org.kylepitcock.legacyconnector.v1_17_1.world.structure.StructureFeature1171;
import org.kylepitcock.legacyconnector.v1_18_2.world.BiomeLoading1182;
import org.slf4j.Logger;

/**
 * Forward stage A0 (1.15.2), biomes as 1.15 mods change them: in their setup they walk {@code ForgeRegistries.BIOMES} (or name {@code Biomes.PLAINS}, a
 * biome object then) and call {@code biome.addFeature(step, feature)} and {@code biome.getMobs(category).add(spawn)} on each biome they want. 1.16 made
 * biomes data, so these become the native extension point: what a mod adds is recorded per biome id and handed to the biome's generation and spawn
 * settings by the layer's biome modifier (the 1.18.2 loading event it posts, {@link BiomeLoading1182}), as a 1.21.1 mod's biome modifier would.
 * <ul>
 *   <li>Before a world exists, {@code ForgeRegistries.BIOMES} answers the game's biomes (the objects of its world generation bootstrap, which
 *       1.21.1 ships), and {@code Biomes.X} the biome of that name; once a world runs, the world's own.</li>
 *   <li>Only additions are carried: removing from {@code getMobs} or from a feature list has no effect (the biome's lists are data now).</li>
 *   <li>A structure of a mod joins the biomes it is added to, but its spacing (a method of the structure in 1.15) is not translated yet.</li>
 *   <li>Biomes a 1.15 mod registers itself are not covered here (that needs the 1.15 biome builder).</li>
 * </ul>
 */
public final class Biomes1152 {
    private static final Logger LOG = LogUtils.getLogger();
    private static final Map<ResourceLocation, List<Object[]>> FEATURES = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, List<Object[]>> SPAWNS = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, List<Object[]>> CARVERS = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, Set<ConfiguredStructureFeature1171<?>>> STRUCTURES = new ConcurrentHashMap<>();
    private static final Map<List<Object>, ConfiguredFeature<?, ?>> CONFIGURED = new ConcurrentHashMap<>();
    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();
    private static volatile boolean subscribed;
    private static volatile legacyconnector.v1_20_1.net.minecraftforge.registries.IForgeRegistry<Biome> beforeWorld;

    /** 1.15's biome field names that later versions renamed or merged (the 1.18.2 stage's {@code Biomes} rows, by the 1.15 name). */
    private static final Map<String, String> RENAMED = Map.ofEntries(
            Map.entry("BADLANDS_PLATEAU", "badlands"), Map.entry("BAMBOO_JUNGLE_HILLS", "bamboo_jungle"), Map.entry("BIRCH_FOREST_HILLS", "birch_forest"),
            Map.entry("DARK_FOREST_HILLS", "dark_forest"), Map.entry("DEEP_WARM_OCEAN", "warm_ocean"), Map.entry("DESERT_HILLS", "desert"),
            Map.entry("DESERT_LAKES", "desert"), Map.entry("GIANT_SPRUCE_TAIGA", "old_growth_spruce_taiga"), Map.entry("GIANT_SPRUCE_TAIGA_HILLS", "old_growth_spruce_taiga"),
            Map.entry("GIANT_TREE_TAIGA", "old_growth_pine_taiga"), Map.entry("GIANT_TREE_TAIGA_HILLS", "old_growth_pine_taiga"),
            Map.entry("GRAVELLY_MOUNTAINS", "windswept_gravelly_hills"), Map.entry("JUNGLE_EDGE", "sparse_jungle"), Map.entry("JUNGLE_HILLS", "jungle"),
            Map.entry("MODIFIED_BADLANDS_PLATEAU", "badlands"), Map.entry("MODIFIED_GRAVELLY_MOUNTAINS", "windswept_gravelly_hills"),
            Map.entry("MODIFIED_JUNGLE", "jungle"), Map.entry("MODIFIED_JUNGLE_EDGE", "sparse_jungle"), Map.entry("MODIFIED_WOODED_BADLANDS_PLATEAU", "wooded_badlands"),
            Map.entry("MOUNTAINS", "windswept_hills"), Map.entry("MOUNTAIN_EDGE", "windswept_hills"), Map.entry("MUSHROOM_FIELD_SHORE", "mushroom_fields"),
            Map.entry("SHATTERED_SAVANNA", "windswept_savanna"), Map.entry("SHATTERED_SAVANNA_PLATEAU", "savanna_plateau"), Map.entry("SNOWY_MOUNTAINS", "snowy_plains"),
            Map.entry("SNOWY_TAIGA_HILLS", "snowy_taiga"), Map.entry("SNOWY_TAIGA_MOUNTAINS", "snowy_taiga"), Map.entry("SNOWY_TUNDRA", "snowy_plains"),
            Map.entry("STONE_SHORE", "stony_shore"), Map.entry("SWAMP_HILLS", "swamp"), Map.entry("TAIGA_HILLS", "taiga"), Map.entry("TAIGA_MOUNTAINS", "taiga"),
            Map.entry("TALL_BIRCH_FOREST", "old_growth_birch_forest"), Map.entry("TALL_BIRCH_HILLS", "old_growth_birch_forest"),
            Map.entry("WOODED_BADLANDS_PLATEAU", "wooded_badlands"), Map.entry("WOODED_HILLS", "forest"), Map.entry("WOODED_MOUNTAINS", "windswept_forest"),
            Map.entry("NETHER", "nether_wastes"), Map.entry("DEFAULT", "plains"));

    private Biomes1152() {}

    private static MinecraftServer server() {
        return ServerLifecycleHooks.getCurrentServer();
    }

    /** The 1.21.1 id of a 1.15 {@code Biomes} field. */
    static ResourceLocation idOfField(String name) {
        return ResourceLocation.withDefaultNamespace(RENAMED.getOrDefault(name, name.toLowerCase(java.util.Locale.ROOT)));
    }

    /** A 1.15 {@code Biomes.X} read (a biome object then, a key since 1.16): the world's biome of that id, else the game's own copy of it. */
    public static Biome vanillaField(String name) {
        ResourceLocation id = idOfField(name);
        MinecraftServer server = server();
        if (server != null) {
            Biome biome = server.registryAccess().registryOrThrow(Registries.BIOME).get(id);
            if (biome != null) return biome;
        }
        return (Biome) org.kylepitcock.legacyconnector.v1_19_2.migrate.BuiltinRegistries1192.vanillaValue(Registries.BIOME, id);
    }

    /**
     * A 1.15 jar's {@code ForgeRegistries.BIOMES}: Forge's handle while a world runs; before one (where 1.15 mods add their ores), a registry of the game's
     * own biomes, so walking it reaches every vanilla biome.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static legacyconnector.v1_20_1.net.minecraftforge.registries.IForgeRegistry forgeBiomes() {
        if (server() != null) return legacyconnector.v1_20_1.net.minecraftforge.registries.ForgeRegistries.BIOMES;
        var registry = beforeWorld;
        if (registry == null) {
            synchronized (Biomes1152.class) {
                registry = beforeWorld;
                if (registry == null) beforeWorld = registry = new legacyconnector.v1_20_1.net.minecraftforge.registries.ForgeRegistryWrapper<>(registry());
            }
        }
        return registry;
    }

    private static volatile Registry<Biome> vanilla;

    /** A 1.15 jar's {@code Registry.BIOME} (a static registry then): the world's biome registry, else the game's own biomes. */
    public static Registry<Biome> registry() {
        MinecraftServer server = server();
        if (server != null) return server.registryAccess().registryOrThrow(Registries.BIOME);
        Registry<Biome> r = vanilla;
        if (r == null) {
            synchronized (Biomes1152.class) {
                r = vanilla;
                if (r == null) vanilla = r = vanillaBiomes();
            }
        }
        return r;
    }

    private static Registry<Biome> vanillaBiomes() {
        MappedRegistry<Biome> registry = new MappedRegistry<>(Registries.BIOME, com.mojang.serialization.Lifecycle.stable());
        for (java.lang.reflect.Field f : net.minecraft.world.level.biome.Biomes.class.getFields()) {
            try {
                if (!(f.get(null) instanceof net.minecraft.resources.ResourceKey<?> key)) continue;
                Object biome = org.kylepitcock.legacyconnector.v1_19_2.migrate.BuiltinRegistries1192.vanillaValue(Registries.BIOME, key.location());
                if (biome instanceof Biome b && !registry.containsKey(key.location())) Registry.register(registry, key.location(), b);
            } catch (ReflectiveOperationException | RuntimeException e) {
                LOG.debug("1.15 biome list: {} skipped", f.getName(), e);
            }
        }
        return registry;
    }

    private static ResourceLocation id(Biome biome) {
        MinecraftServer server = server();
        ResourceLocation id = server == null ? null : server.registryAccess().registryOrThrow(Registries.BIOME).getKey(biome);
        if (id == null) id = org.kylepitcock.legacyconnector.v1_19_2.migrate.BuiltinRegistries1192.vanillaName(biome);
        if (id == null && beforeWorld != null) id = beforeWorld.getKey(biome);
        return id;
    }

    private static ResourceLocation target(Biome biome, String what) {
        ResourceLocation id = id(biome);
        if (id == null && WARNED.add(what)) LOG.warn("A 1.15.2 mod added a {} to a biome the layer has no id for; it is left out", what);
        return id;
    }

    /** 1.15's {@code biome.addFeature(step, feature)}: the feature joins the biome's step when the biome loads. */
    public static void addFeature(Biome biome, GenerationStep.Decoration step, ConfiguredFeature<?, ?> feature) {
        if (structureOf(feature) != null) return;   // the step that built a started structure's pieces: 1.21.1 does that itself
        ResourceLocation id = target(biome, "feature");
        if (id == null) return;
        FEATURES.computeIfAbsent(id, k -> new CopyOnWriteArrayList<>()).add(new Object[] {step, feature});
        subscribe();
    }

    /** 1.15's {@code biome.addCarver(step, carver)}: the carver joins the biome's when the biome loads. */
    public static void addCarver(Biome biome, GenerationStep.Carving step, ConfiguredWorldCarver<?> carver) {
        ResourceLocation id = target(biome, "carver");
        if (id == null) return;
        CARVERS.computeIfAbsent(id, k -> new CopyOnWriteArrayList<>()).add(new Object[] {step, carver});
        subscribe();
    }

    /** 1.15's protected {@code biome.addSpawn(category, spawn)} (mods reach it with an access transformer). */
    public static void addSpawn(Biome biome, MobCategory category, MobSpawnSettings.SpawnerData spawn) {
        ResourceLocation id = target(biome, "spawn");
        if (id == null) return;
        SPAWNS.computeIfAbsent(id, k -> new CopyOnWriteArrayList<>()).add(new Object[] {category, spawn});
        subscribe();
    }

    /**
     * 1.15's {@code structure.configured(config)}, a configured feature then. Mods call it once per biome in a loop; the same structure and
     * configuration answer the same object, so that it stays one structure in 1.21.1.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static ConfiguredFeature<?, ?> configuredStructure(StructureFeature1171 structure, FeatureConfiguration config) {
        return CONFIGURED.computeIfAbsent(List.of(structure, config), k -> new ConfiguredFeature<>(new LegacyStructureStep1152(structure.configured(config)), NoneFeatureConfiguration.INSTANCE));
    }

    /** The structure of what {@link #configuredStructure} made, also inside {@code decorated(...)}; null for any other feature. */
    private static ConfiguredStructureFeature1171<?> structureOf(ConfiguredFeature<?, ?> feature) {
        ConfiguredFeature<?, ?> f = feature;
        for (int depth = 0; f != null && depth < 8; depth++) {
            if (f.feature() instanceof LegacyStructureStep1152 step) return step.structure;
            f = f.config() instanceof DecoratedFeature1171.Config c && c.feature().isBound() ? c.feature().value() : null;
        }
        return null;
    }

    /** 1.15's {@code biome.addStructureStart(configuredStructure)}: the structure may start in the biome (its biomes since 1.18). */
    public static void addStructureStart(Biome biome, ConfiguredFeature<?, ?> feature) {
        ConfiguredStructureFeature1171<?> structure = structureOf(feature);
        ResourceLocation id = target(biome, "structure");
        if (id == null || structure == null) return;
        STRUCTURES.computeIfAbsent(id, k -> ConcurrentHashMap.newKeySet()).add(structure);
        subscribe();
    }

    /** 1.15's {@code biome.isValidStart(structure)}: whether the structure starts in the biome: one a mod added, or one of the running world. */
    public static boolean isValidStart(Biome biome, StructureFeature1171<?> structure) {
        ResourceLocation id = id(biome);
        if (id == null) return false;
        for (ConfiguredStructureFeature1171<?> s : STRUCTURES.getOrDefault(id, Set.of())) if (s.feature == structure) return true;
        MinecraftServer server = server();
        if (server == null) return false;
        var holder = server.registryAccess().registryOrThrow(Registries.BIOME).wrapAsHolder(biome);
        for (var s : server.registryAccess().registryOrThrow(Registries.STRUCTURE)) {
            if (s instanceof ConfiguredStructureFeature1171<?> c && c.feature == structure && s.biomes().contains(holder)) return true;
        }
        return false;
    }

    /**
     * 1.15's {@code biome.getMobs(category)} (a mutable list then): the biome's spawns of the category; what the mod adds to the list joins the biome's
     * spawns when the biome loads.
     */
    public static List<MobSpawnSettings.SpawnerData> getMobs(Biome biome, MobCategory category) {
        ResourceLocation id = id(biome);
        return new Additions(biome.getMobSettings().getMobs(category).unwrap(), id, category);
    }

    private static final class Additions extends ArrayList<MobSpawnSettings.SpawnerData> {
        private final ResourceLocation biome;
        private final MobCategory category;

        Additions(Collection<MobSpawnSettings.SpawnerData> current, ResourceLocation biome, MobCategory category) {
            super(current);
            this.biome = biome;
            this.category = category;
        }

        private void record(MobSpawnSettings.SpawnerData spawn) {
            if (biome == null || spawn == null) return;
            SPAWNS.computeIfAbsent(biome, k -> new CopyOnWriteArrayList<>()).add(new Object[] {category, spawn});
            subscribe();
        }

        @Override
        public boolean add(MobSpawnSettings.SpawnerData spawn) {
            record(spawn);
            return super.add(spawn);
        }

        @Override
        public void add(int index, MobSpawnSettings.SpawnerData spawn) {
            record(spawn);
            super.add(index, spawn);
        }

        @Override
        public boolean addAll(Collection<? extends MobSpawnSettings.SpawnerData> spawns) {
            spawns.forEach(this::record);
            return super.addAll(spawns);
        }
    }

    private static void subscribe() {
        if (subscribed) return;
        synchronized (Biomes1152.class) {
            if (subscribed) return;
            NeoForge.EVENT_BUS.addListener(Biomes1152::onBiomeLoading);
            subscribed = true;
        }
    }

    /** The layer's biome modifier loads a biome: the features and spawns 1.15 mods added to it. */
    private static void onBiomeLoading(BiomeLoading1182 event) {
        ResourceLocation id = event.getName();
        for (Object[] f : FEATURES.getOrDefault(id, List.of())) {
            try {
                org.kylepitcock.legacyconnector.v1_17_1.world.Features1171.addFeature(event.getGeneration(), (GenerationStep.Decoration) f[0], (ConfiguredFeature<?, ?>) f[1]);
            } catch (RuntimeException | LinkageError e) {
                if (WARNED.add("f" + id)) LOG.warn("A 1.15.2 feature could not be added to biome {}: {}", id, e.toString());
            }
        }
        for (Object[] c : CARVERS.getOrDefault(id, List.of())) {
            event.getGeneration().addCarver((GenerationStep.Carving) c[0], net.minecraft.core.Holder.direct((ConfiguredWorldCarver<?>) c[1]));
        }
        for (ConfiguredStructureFeature1171<?> s : STRUCTURES.getOrDefault(id, Set.of())) {
            org.kylepitcock.legacyconnector.v1_17_1.world.structure.Structures1171.addStructureStart(event.getGeneration(), s);
        }
        for (Object[] s : SPAWNS.getOrDefault(id, List.of())) event.getSpawns().addSpawn((MobCategory) s[0], (MobSpawnSettings.SpawnerData) s[1]);
    }

    /** 1.15's {@code biome.getDescriptionId()}: {@code biome.<namespace>.<path>} of its id. */
    public static String getDescriptionId(Biome biome) {
        ResourceLocation id = id(biome);
        return id == null ? "biome.minecraft.plains" : net.minecraft.Util.makeDescriptionId("biome", id);
    }

    /** 1.15's {@code biome.getName()}: the translated name of its id. */
    public static net.minecraft.network.chat.Component getName(Biome biome) {
        return net.minecraft.network.chat.Component.translatable(getDescriptionId(biome));
    }

    /** 1.15's {@code biome.getCreatureProbability()} (1.16 moved it to the spawn settings). */
    public static float getCreatureProbability(Biome biome) {
        return biome.getMobSettings().getCreatureProbability();
    }

    /** The key of a 1.15 biome object, for calls that take a key since 1.16 ({@code BiomeDictionary}). */
    public static net.minecraft.resources.ResourceKey<Biome> key(Biome biome) {
        ResourceLocation id = id(biome);
        return id == null ? net.minecraft.world.level.biome.Biomes.PLAINS : net.minecraft.resources.ResourceKey.create(Registries.BIOME, id);
    }
}
