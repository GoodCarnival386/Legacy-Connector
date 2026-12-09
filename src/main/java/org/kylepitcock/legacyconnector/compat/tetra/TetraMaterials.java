package org.kylepitcock.legacyconnector.compat.tetra;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import net.neoforged.fml.ModList;
import org.kylepitcock.legacyconnector.compat.MetalCatalog;
import org.kylepitcock.legacyconnector.compat.MetalCatalog.Metal;
import org.kylepitcock.legacyconnector.core.pack.GeneratedPack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Tetra (labelled compat, keyed by mod id {@code tetra}): Tetra builds modular tools from data-driven materials, and ships materials for the
 * vanilla metals and gems only. Every other mod's ingot and gem (legacy ore dictionary entries {@code ingotX}/{@code gemX} of every hosted
 * mod, modern items named {@code x_ingot}/{@code x_gem}, and every Tinkers' Construct 1.7.10 tool material) becomes a Tetra material the way a Tetra add-on data pack adds one: one
 * material per metal name, matching every mod's item of that name, stats taken from the metal's own tool tier (a legacy
 * {@code ToolMaterial} repaired with the ingot or named after it, else a modern tier of a {@code <metal>_pickaxe}/{@code _sword}), else
 * Tetra's copper or a mid gem. The tint is the item texture's average colour. Metals Tetra or its add-ons already have are left alone.
 * Data: {@code data/tetra/materials/metal/<name>.json} or {@code gem/<name>.json} (the folders Tetra's modules take materials from); names: {@code tetra.material.<name>} in a generated lang file.
 */
public final class TetraMaterials implements GeneratedPack.Contributor {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/TetraMaterials");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String MOD = "tetra";
    /** The tool tier names Tetra knows ({@code data/tetra/tiers/vanilla.json}), lowest first. */
    private static final List<String> LEVELS = List.of("wood", "gold", "stone", "iron", "diamond", "netherite");

    private static volatile List<Metal> metals;

    @Override
    public void contribute(PackType type, Map<String, Supplier<byte[]>> out) {
        if (!loaded()) return;
        List<Metal> all = metals(out);
        if (all.isEmpty()) return;
        if (type == PackType.SERVER_DATA) {
            // in Tetra's category folders: its modules take materials by folder ("tetra:metal/", "tetra:gem/"), so a folder of our own was offered
            // by no tool or weapon part
            for (Metal m : all) put(out, "data/tetra/materials/" + (m.gem ? "gem/" : "metal/") + m.name + ".json", GSON.toJson(material(m)));
            LOG.info("Added {} Tetra materials for other mods' metals and gems: {}", all.size(), all.stream().map(m -> m.name + " (" + m.stats.source() + ")").toList());
        } else {
            JsonObject lang = new JsonObject();
            for (Metal m : all) {
                String name = MetalCatalog.title(m.name);
                lang.addProperty("tetra.material." + m.name, name);
                lang.addProperty("tetra.material." + m.name + ".prefix", name);
            }
            put(out, "assets/legacyconnector_tetra/lang/en_us.json", GSON.toJson(lang));
        }
    }

    @Override
    public String toString() {
        return "tetra materials";
    }

    private static boolean loaded() {
        try {
            return ModList.get() != null && ModList.get().isLoaded(MOD);
        } catch (RuntimeException e) {
            return false;
        }
    }

    // ------------------------------------------------------------------ collection

    /** Computed once (registries and the ore dictionary are complete by the first pack); colours read from the first pack that has the textures. */
    private static synchronized List<Metal> metals(Map<String, Supplier<byte[]>> out) {
        if (metals == null) {
            try {
                metals = collect();
            } catch (RuntimeException | LinkageError e) {
                LOG.warn("Could not collect metals for Tetra materials", e);
                metals = List.of();
            }
        }
        for (Metal m : metals) {
            MetalCatalog.colorOf(m, out);
        }
        return metals;
    }

    private static List<Metal> collect() {
        Existing existing = existing();
        List<Metal> out = new ArrayList<>();
        for (Metal m : MetalCatalog.collect(true).values()) {
            if (existing.keys.contains(m.name) || !MetalCatalog.toolWorthy(m)) continue;
            m.items.removeIf(i -> existing.items.contains(BuiltInRegistries.ITEM.getKey(i).toString()));
            if (!m.items.isEmpty()) out.add(m);
        }
        return List.copyOf(out);
    }

    private record Existing(Set<String> keys, Set<String> items) {}

    /** The material keys and items of the Tetra materials that exist (Tetra's own and its add-ons' data in mod jars). */
    private static Existing existing() {
        Set<String> keys = new HashSet<>(List.of("iron", "gold", "copper", "netherite", "diamond", "emerald", "amethyst", "lapis", "quartz"));
        Set<String> items = new HashSet<>();
        for (var info : ModList.get().getModFiles()) {
            try {
                Path dir = info.getFile().findResource("data", MOD, "materials");
                if (dir == null || !Files.isDirectory(dir)) continue;
                try (var walk = Files.walk(dir)) {
                    for (Path file : (Iterable<Path>) walk.filter(f -> f.toString().endsWith(".json"))::iterator) {
                        try {
                            JsonElement e = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
                            if (!e.isJsonObject()) continue;
                            JsonObject o = e.getAsJsonObject();
                            if (o.has("key")) keys.add(o.get("key").getAsString());
                            JsonObject mat = o.has("material") && o.get("material").isJsonObject() ? o.getAsJsonObject("material") : null;
                            if (mat != null && mat.has("items") && mat.get("items").isJsonArray()) {
                                for (JsonElement i : mat.getAsJsonArray("items")) items.add(i.getAsString());
                            }
                        } catch (RuntimeException | java.io.IOException ignored) {
                            // a file that does not parse is no material
                        }
                    }
                }
            } catch (RuntimeException | java.io.IOException ignored) {
                // a mod file that cannot be listed has no materials for us
            }
        }
        return new Existing(keys, items);
    }

    // ------------------------------------------------------------------ output

    private static JsonObject material(Metal m) {
        MetalCatalog.Stats s = m.stats;
        int rank = LEVELS.indexOf(s.level());
        JsonObject o = new JsonObject();
        o.addProperty("key", m.name);
        o.addProperty("category", m.gem ? "gem" : "metal");
        // Tetra's own: iron 5 (tier damage 2), diamond 6 (3); copper 4
        o.addProperty("primary", round(clamp(s.damage() + 3.0F, 1.0F, 15.0F)));
        o.addProperty("secondary", m.gem ? 2.9F : 3.8F);
        o.addProperty("tertiary", m.gem ? 0.0F : 3.0F);
        o.addProperty("durability", Math.max(1, s.uses()));
        o.addProperty("integrityCost", rank <= 2 ? 1 : 2);
        o.addProperty("integrityGain", m.gem ? 2 : 5);
        // Tetra's own: enchantability x 6 (iron 14 -> 84, diamond 10 -> 60)
        o.addProperty("magicCapacity", Math.max(20, Math.min(150, s.enchantability() * 6)));
        o.addProperty("toolLevel", "minecraft:" + s.level());
        o.addProperty("toolEfficiency", round(clamp(s.speed(), 1.0F, 30.0F)));
        JsonObject tints = new JsonObject();
        String hex = String.format(Locale.ROOT, "%06x", m.color & 0xFFFFFF);
        tints.addProperty("glyph", hex);
        tints.addProperty("texture", hex);
        o.add("tints", tints);
        JsonArray textures = new JsonArray();
        for (String t : m.gem ? new String[] {"shiny", "crude"} : new String[] {"metal", "default"}) textures.add(t);
        o.add("textures", textures);
        JsonObject material = new JsonObject();
        JsonArray items = new JsonArray();
        for (Item i : m.items) items.add(BuiltInRegistries.ITEM.getKey(i).toString());
        material.add("items", items);
        o.add("material", material);
        // the hammer a material needs, one step below its own tier as Tetra's are (iron: gold, diamond: stone, netherite: iron)
        JsonObject required = new JsonObject();
        required.addProperty("hammer_dig", "minecraft:" + (rank <= 2 ? "wood" : rank == 3 ? "gold" : rank == 4 ? "stone" : "iron"));
        o.add("requiredTools", required);
        return o;
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static float round(float v) {
        return Math.round(v * 10.0F) / 10.0F;
    }

    private static void put(Map<String, Supplier<byte[]>> out, String path, String json) {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        out.put(path, () -> bytes);
    }
}
