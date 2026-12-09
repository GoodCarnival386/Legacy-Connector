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
 * Data: {@code data/tetra/materials/legacyconnector/<name>.json}; names: {@code tetra.material.<name>} in a generated lang file.
 */
public final class TetraMaterials implements GeneratedPack.Contributor {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/TetraMaterials");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String MOD = "tetra";
    private static final Pattern SUFFIX = Pattern.compile("^([a-z][a-z0-9]*(?:_[a-z0-9]+)*?)_(ingot|gem)$");
    private static final Pattern PREFIX = Pattern.compile("^(ingot|gem)_([a-z][a-z0-9]*(?:_[a-z0-9]+)*)$");
    private static final Pattern VALID = Pattern.compile("^[a-z][a-z0-9_]{1,31}$");

    /** The tool tier names Tetra knows ({@code data/tetra/tiers/vanilla.json}), lowest first. */
    private static final List<String> LEVELS = List.of("wood", "gold", "stone", "iron", "diamond", "netherite");

    private record Stats(int uses, float speed, float damage, int enchantability, String level, String source) {}

    private static final class Metal {
        final String name;
        final boolean gem;
        final Set<Item> items = new LinkedHashSet<>();
        Stats stats;
        Integer color;

        Metal(String name, boolean gem) {
            this.name = name;
            this.gem = gem;
        }
    }

    private static volatile List<Metal> metals;

    @Override
    public void contribute(PackType type, Map<String, Supplier<byte[]>> out) {
        if (!loaded()) return;
        List<Metal> all = metals(out);
        if (all.isEmpty()) return;
        if (type == PackType.SERVER_DATA) {
            for (Metal m : all) put(out, "data/tetra/materials/legacyconnector/" + m.name + ".json", GSON.toJson(material(m)));
            LOG.info("Added {} Tetra materials for other mods' metals and gems: {}", all.size(), all.stream().map(m -> m.name + " (" + m.stats.source + ")").toList());
        } else {
            JsonObject lang = new JsonObject();
            for (Metal m : all) {
                String name = title(m.name);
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
            if (m.color == null) m.color = color(m, out);
        }
        return metals;
    }

    private static List<Metal> collect() {
        Map<String, Metal> found = new TreeMap<>();
        fromTinkers(found);
        fromOreDictionary(found);
        fromRegistry(found);
        Existing existing = existing();
        List<Metal> out = new ArrayList<>();
        for (Metal m : found.values()) {
            if (existing.keys.contains(m.name)) continue;
            m.items.removeIf(i -> existing.items.contains(BuiltInRegistries.ITEM.getKey(i).toString()));
            m.items.removeIf(i -> BuiltInRegistries.ITEM.getKey(i).getNamespace().equals("minecraft"));
            if (m.items.isEmpty()) continue;
            if (m.stats == null) m.stats = stats(m);
            out.add(m);
        }
        return List.copyOf(out);
    }

    private static Metal metal(Map<String, Metal> found, String name, boolean gem) {
        if (!VALID.matcher(name).matches()) return null;
        Metal m = found.get(name);
        if (m == null) found.put(name, m = new Metal(name, gem));
        return m.gem == gem ? m : null;
    }

    /** Legacy ore dictionary names {@code ingotTin}, {@code gemRuby} of every hosted 1.7.10-era mod. */
    private static void fromOreDictionary(Map<String, Metal> found) {
        String[] names;
        try {
            names = legacyconnector.v1_7_10.net.minecraftforge.oredict.OreDictionary.getOreNames();
        } catch (RuntimeException | LinkageError e) {
            return;
        }
        for (String ore : names) {
            boolean gem;
            String rest;
            if (ore.startsWith("ingot") && ore.length() > 5 && Character.isUpperCase(ore.charAt(5))) {
                gem = false;
                rest = ore.substring(5);
            } else if (ore.startsWith("gem") && ore.length() > 3 && Character.isUpperCase(ore.charAt(3))) {
                gem = true;
                rest = ore.substring(3);
            } else continue;
            Metal m = metal(found, snake(rest), gem);
            if (m == null) continue;
            try {
                for (var stack : legacyconnector.v1_7_10.net.minecraftforge.oredict.OreDictionary.getOres(ore)) {
                    if (stack == null || stack.getItem() == null) continue;
                    var single = stack.getItemDamage() == 32767 ? new legacyconnector.v1_7_10.net.minecraft.item.ItemStack(stack.getItem(), 1, 0) : stack;
                    var modern = legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$toModern(single);
                    if (!modern.isEmpty()) m.items.add(modern.getItem());
                }
            } catch (RuntimeException | LinkageError e) {
                // an entry that cannot be resolved is left out
            }
        }
    }

    /** Modern items (and legacy items of versions without an ore dictionary here) named {@code tin_ingot}, {@code ingot_tin}, {@code ruby_gem}. */
    private static void fromRegistry(Map<String, Metal> found) {
        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (id.getNamespace().equals("minecraft")) continue;
            String path = id.getPath();
            String name;
            boolean gem;
            Matcher s = SUFFIX.matcher(path);
            Matcher p = PREFIX.matcher(path);
            if (s.matches()) {
                name = s.group(1);
                gem = s.group(2).equals("gem");
            } else if (p.matches()) {
                name = p.group(2);
                gem = p.group(1).equals("gem");
            } else continue;
            if (name.startsWith("raw_") || name.contains("nugget") || name.contains("block") || name.contains("dust")) continue;
            Metal m = metal(found, name, gem);
            if (m != null) m.items.add(item);
        }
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

    /**
     * Tinkers' Construct 1.7.10 tool materials (its own and every add-on's: ChromatiCraft's Chromastone, Thaumcraft's Thaumium...), read from
     * {@code TConstructRegistry.toolMaterials} with their Tinkers stats and colour; their items are the ones {@code PatternBuilder} turns into
     * parts of that material. They come first: an ingot of the same name only adds its items.
     */
    private static void fromTinkers(Map<String, Metal> found) {
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        try {
            Class<?> registry = Class.forName("tconstruct.library.TConstructRegistry", true, loader);
            Map<?, ?> tools = (Map<?, ?>) registry.getField("toolMaterials").get(null);
            Map<Integer, Set<Item>> items = tinkersItems(loader);
            int added = 0;
            for (Map.Entry<?, ?> e : tools.entrySet()) {
                Object tm = e.getValue();
                String name = snake(String.valueOf(field(tm, "materialName"))).replaceAll("[^a-z0-9_]", "");
                Set<Item> its = items.getOrDefault(((Number) e.getKey()).intValue(), Set.of());
                if (its.isEmpty()) continue;
                boolean gem = its.stream().anyMatch(i -> BuiltInRegistries.ITEM.getKey(i).getPath().contains("gem"));
                Metal m = metal(found, name, gem);
                if (m == null) continue;
                m.items.addAll(its);
                int harvest = intField(tm, "harvestLevel", 2);
                String level = harvest <= 0 ? "wood" : harvest == 1 ? "stone" : harvest == 2 ? "iron" : harvest == 3 ? "diamond" : "netherite";
                // Tinkers: mining speed in hundredths (iron 600), attack as the head's damage bonus (iron 2); no enchantability (a mid value)
                m.stats = new Stats(intField(tm, "durability", 250), intField(tm, "miningspeed", 600) / 100.0F, intField(tm, "attack", 2), 12, level,
                        "Tinkers material " + field(tm, "materialName"));
                int color = intField(tm, "primaryColor", 0);
                if (color != 0) m.color = color & 0xFFFFFF;
                added++;
            }
            LOG.info("Read {} Tinkers' Construct materials for Tetra", added);
        } catch (ClassNotFoundException ignored) {
            // Tinkers' Construct 1.7.10 is not installed
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOG.warn("Could not read the Tinkers' Construct materials", e);
        }
    }

    /** Tinkers material id -> the items PatternBuilder makes its parts from. */
    private static Map<Integer, Set<Item>> tinkersItems(ClassLoader loader) throws ReflectiveOperationException {
        Class<?> builderClass = Class.forName("tconstruct.library.crafting.PatternBuilder", true, loader);
        Object builder = builderClass.getField("instance").get(null);
        List<?> keys = (List<?>) builderClass.getField("materials").get(builder);
        Map<?, ?> sets = (Map<?, ?>) builderClass.getField("materialSets").get(builder);
        Map<Integer, Set<Item>> out = new java.util.HashMap<>();
        for (Object key : keys) {
            Object set = sets.get(field(key, "key"));
            Object item = field(key, "item");
            if (set == null || !(item instanceof legacyconnector.v1_7_10.net.minecraft.item.Item legacy)) continue;
            int damage = intField(key, "damage", 0);
            var modern = legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$toModern(
                    new legacyconnector.v1_7_10.net.minecraft.item.ItemStack(legacy, 1, damage == 32767 ? 0 : damage));
            if (modern.isEmpty()) continue;
            out.computeIfAbsent(intField(set, "materialID", -1), k -> new LinkedHashSet<>()).add(modern.getItem());
        }
        return out;
    }

    private static Object field(Object o, String name) throws ReflectiveOperationException {
        Class<?> c = o.getClass();
        while (c != null) {
            try {
                java.lang.reflect.Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(o);
            } catch (NoSuchFieldException e) {
                c = c.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static int intField(Object o, String name, int fallback) {
        try {
            Object v = field(o, name);
            return v instanceof Number n ? n.intValue() : fallback;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return fallback;
        }
    }

    // ------------------------------------------------------------------ stats

    private static Stats stats(Metal m) {
        Stats legacy = legacyToolMaterial(m);
        if (legacy != null) return legacy;
        Stats modern = modernTier(m);
        if (modern != null) return modern;
        return m.gem ? new Stats(800, 7.0F, 2.0F, 12, "iron", "default gem") : new Stats(180, 5.0F, 1.0F, 13, "iron", "default metal");
    }

    /** A 1.7.10 {@code Item.ToolMaterial} repaired with one of the metal's items, or named after the metal ({@code TIN}, {@code MOD_TIN}). */
    private static Stats legacyToolMaterial(Metal m) {
        legacyconnector.v1_7_10.net.minecraft.item.Item.ToolMaterial[] all;
        try {
            all = legacyconnector.v1_7_10.net.minecraft.item.Item.ToolMaterial.values();
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
        String letters = m.name.replace("_", "");
        legacyconnector.v1_7_10.net.minecraft.item.Item.ToolMaterial byName = null;
        for (var tm : all) {
            if (tm.ordinal() < 5) continue;
            try {
                var repair = tm.customCraftingMaterial;
                if (repair != null) {
                    var modern = legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$toModern(new legacyconnector.v1_7_10.net.minecraft.item.ItemStack(repair, 1, 0));
                    if (!modern.isEmpty() && m.items.contains(modern.getItem())) return legacy(tm, "legacy tool material " + tm.name());
                }
            } catch (RuntimeException | LinkageError ignored) {
                // a repair item that cannot be resolved does not match
            }
            String n = tm.name().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
            if (byName == null && (n.equals(letters) || (n.endsWith(letters) && n.length() - letters.length() <= 16))) byName = tm;
        }
        return byName == null ? null : legacy(byName, "legacy tool material " + byName.name());
    }

    private static Stats legacy(legacyconnector.v1_7_10.net.minecraft.item.Item.ToolMaterial tm, String source) {
        int h = tm.getHarvestLevel();
        String level = h <= 0 ? "wood" : h == 1 ? "stone" : h == 2 ? "iron" : h == 3 ? "diamond" : "netherite";
        return new Stats(tm.getMaxUses(), tm.getEfficiencyOnProperMaterial(), tm.getDamageVsEntity(), tm.getEnchantability(), level, source);
    }

    /** The tier of a modern tool made of the metal: {@code <metal>_pickaxe} first, then the other tools. */
    private static Stats modernTier(Metal m) {
        List<String> paths = List.of(m.name + "_pickaxe", "pickaxe_" + m.name, m.name + "_sword", "sword_" + m.name, m.name + "_axe", m.name + "_shovel");
        for (String path : paths) {
            for (String ns : namespaces(m)) {
                Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(ns, path));
                if (item instanceof TieredItem tiered) return modern(tiered.getTier(), "tier of " + ns + ":" + path);
            }
        }
        // any mod's tool of that name
        Set<String> wanted = new HashSet<>(paths);
        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof TieredItem tiered && wanted.contains(BuiltInRegistries.ITEM.getKey(item).getPath())) {
                return modern(tiered.getTier(), "tier of " + BuiltInRegistries.ITEM.getKey(item));
            }
        }
        return null;
    }

    private static Set<String> namespaces(Metal m) {
        Set<String> out = new LinkedHashSet<>();
        for (Item i : m.items) out.add(BuiltInRegistries.ITEM.getKey(i).getNamespace());
        return out;
    }

    private static Stats modern(Tier tier, String source) {
        String tag = tier.getIncorrectBlocksForDrops().location().getPath();
        String level;
        if (tag.contains("wooden")) level = "wood";
        else if (tag.contains("gold")) level = "gold";
        else if (tag.contains("stone")) level = "stone";
        else if (tag.contains("iron")) level = "iron";
        else if (tag.contains("diamond")) level = "diamond";
        else if (tag.contains("netherite")) level = "netherite";
        else level = tier.getUses() >= 2000 ? "netherite" : tier.getUses() >= 1000 ? "diamond" : tier.getUses() >= 200 ? "iron" : "stone";
        return new Stats(tier.getUses(), tier.getSpeed(), tier.getAttackDamageBonus(), tier.getEnchantmentValue(), level, source);
    }

    // ------------------------------------------------------------------ output

    private static JsonObject material(Metal m) {
        Stats s = m.stats;
        int rank = LEVELS.indexOf(s.level);
        JsonObject o = new JsonObject();
        o.addProperty("key", m.name);
        o.addProperty("category", m.gem ? "gem" : "metal");
        // Tetra's own: iron 5 (tier damage 2), diamond 6 (3); copper 4
        o.addProperty("primary", round(clamp(s.damage + 3.0F, 1.0F, 15.0F)));
        o.addProperty("secondary", m.gem ? 2.9F : 3.8F);
        o.addProperty("tertiary", m.gem ? 0.0F : 3.0F);
        o.addProperty("durability", Math.max(1, s.uses));
        o.addProperty("integrityCost", rank <= 2 ? 1 : 2);
        o.addProperty("integrityGain", m.gem ? 2 : 5);
        // Tetra's own: enchantability x 6 (iron 14 -> 84, diamond 10 -> 60)
        o.addProperty("magicCapacity", Math.max(20, Math.min(150, s.enchantability * 6)));
        o.addProperty("toolLevel", "minecraft:" + s.level);
        o.addProperty("toolEfficiency", round(clamp(s.speed, 1.0F, 30.0F)));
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

    // ------------------------------------------------------------------ colour

    /** Average colour of the opaque pixels of the first item's texture (layer0 of its item model); a grey from the name otherwise. */
    private static int color(Metal m, Map<String, Supplier<byte[]>> out) {
        for (Item item : m.items) {
            try {
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
                String texture = layer0(id, out);
                if (texture == null) continue;
                ResourceLocation tex = ResourceLocation.parse(texture);
                byte[] png = read("assets/" + tex.getNamespace() + "/textures/" + tex.getPath() + ".png", out);
                if (png == null) continue;
                Integer avg = average(png);
                if (avg != null) return avg;
            } catch (RuntimeException | LinkageError ignored) {
                // next item
            }
        }
        int h = m.name.hashCode();
        int base = 0x90 + (h & 0x3F);
        return (base << 16) | ((base - ((h >> 6) & 0x1F)) << 8) | (base - ((h >> 11) & 0x2F));
    }

    private static String layer0(ResourceLocation id, Map<String, Supplier<byte[]>> out) {
        String model = id.getNamespace() + ":item/" + id.getPath();
        for (int depth = 0; depth < 4 && model != null; depth++) {
            ResourceLocation rl = ResourceLocation.parse(model);
            byte[] json = read("assets/" + rl.getNamespace() + "/models/" + rl.getPath() + ".json", out);
            if (json == null) return null;
            JsonObject o = JsonParser.parseString(new String(json, StandardCharsets.UTF_8)).getAsJsonObject();
            if (o.has("textures") && o.getAsJsonObject("textures").has("layer0")) return o.getAsJsonObject("textures").get("layer0").getAsString();
            model = o.has("parent") ? o.get("parent").getAsString() : null;
            if (model != null && !model.contains(":")) model = "minecraft:" + model;
        }
        return null;
    }

    private static byte[] read(String path, Map<String, Supplier<byte[]>> out) {
        Supplier<byte[]> generated = out.get(path);
        if (generated != null) {
            try {
                return generated.get();
            } catch (RuntimeException e) {
                return null;
            }
        }
        for (var info : ModList.get().getModFiles()) {
            try {
                Path p = info.getFile().findResource(path);
                if (p != null && Files.isRegularFile(p)) return Files.readAllBytes(p);
            } catch (RuntimeException | java.io.IOException ignored) {
                // not in this file
            }
        }
        return null;
    }

    private static Integer average(byte[] png) {
        try (InputStream in = new ByteArrayInputStream(png)) {
            BufferedImage img = javax.imageio.ImageIO.read(in);
            if (img == null) return null;
            long r = 0, g = 0, b = 0, n = 0;
            for (int y = 0; y < img.getHeight(); y++) {
                for (int x = 0; x < img.getWidth(); x++) {
                    int argb = img.getRGB(x, y);
                    if ((argb >>> 24) < 128) continue;
                    r += (argb >> 16) & 0xFF;
                    g += (argb >> 8) & 0xFF;
                    b += argb & 0xFF;
                    n++;
                }
            }
            if (n == 0) return null;
            int ar = (int) (r / n), ag = (int) (g / n), ab = (int) (b / n);
            // Tetra's metal textures are light grey before the tint: lift dark averages so the part keeps its shading
            int max = Math.max(ar, Math.max(ag, ab));
            if (max > 0 && max < 0xB0) {
                float k = 0xB0 / (float) max;
                ar = Math.min(255, Math.round(ar * k));
                ag = Math.min(255, Math.round(ag * k));
                ab = Math.min(255, Math.round(ab * k));
            }
            return (ar << 16) | (ag << 8) | ab;
        } catch (java.io.IOException | RuntimeException | LinkageError e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ helpers

    private static String snake(String camel) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < camel.length(); i++) {
            char c = camel.charAt(i);
            if (Character.isUpperCase(c) && i > 0 && !Character.isUpperCase(camel.charAt(i - 1))) sb.append('_');
            sb.append(Character.toLowerCase(c));
        }
        return sb.toString();
    }

    private static String title(String snake) {
        StringBuilder sb = new StringBuilder();
        for (String w : snake.split("_")) {
            if (w.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return sb.toString();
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
