package org.kylepitcock.legacyconnector.compat.tetra;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import org.kylepitcock.legacyconnector.compat.MetalCatalog;
import org.kylepitcock.legacyconnector.compat.MetalCatalog.Metal;

/**
 * Tetra materials for other mods' hides, scales, fibres, bones and rods (the materials of Tetra's handles, bindings, straps, grips and bone
 * heads; Tetranomicon's categories for other mods' items). Only the hand-reviewed items of legacyconnector/tetra-extra-materials.tsv become
 * materials (guessing by item name took tool parts made of bone and tools named rods); categories skin, scale, fibre, bone and rod. Their stats are Tetra's own leather, turtle
 * scute and string, scaled by the listed tier (how much goes into making it) or the item's rarity, whichever is higher, as Tetra's phantom membrane and
 * dragon sinew are worth more than string.
 */
final class TetraExtraMaterials {
    private TetraExtraMaterials() {}

    /** One category's base material (Tetra's own of that category) and how it is recognised. */
    record Template(String category, float primary, float secondary, float tertiary, int durability, int integrityGain,
                    int magic, String toolLevel, float efficiency, String requiredTool, String requiredLevel, String[] textures, String source) {}

    /** The categories, with Tetra's own material of each as the base. */
    static final Map<String, Template> TEMPLATES = new LinkedHashMap<>();

    static {
        add(new Template("scale", 3.8F, 1.5F, 3.0F, 220, 4, 88,
                null, 0.0F, "cut", "gold", new String[] {"scale", "skin", "crude", "default"}, "like Tetra's turtle scute"));
        add(new Template("skin", 3.0F, 2.0F, 4.5F, 198, 4, 90,
                null, 0.0F, "cut", "gold", new String[] {"skin", "crude", "default"}, "like Tetra's leather"));
        add(new Template("fibre", 1.0F,
                0.8F, 3.0F, 200, 3, 90, null, 0.0F, "cut", "wood", new String[] {"crude", "default"}, "like Tetra's string"));
        // Tetranomicon's horns, teeth and tusks are bone materials: Tetra's bone (stone level, mines)
        add(new Template("bone", 5.0F, 1.9F, 4.5F, 120, 5, 108, "stone", 4.5F, "hammer_dig", "wood", new String[] {"bone", "crude"}, "like Tetra's bone"));
        // rods (handles): between Tetra's stick and blaze rod
        add(new Template("rod", 3.5F, 0.5F, 3.0F, 111, 5, 100, null, 0.0F, "hammer_dig", "wood",
                new String[] {"crude", "default"}, "like Tetra's blaze rod"));
    }

    private static void add(Template t) {
        TEMPLATES.put(t.category, t);
    }

    /** The hand-reviewed list (legacyconnector/tetra-extra-materials.tsv): item id, category, tier (method rank + source difficulty). */
    record Listed(ResourceLocation item, String category, int tier) {}

    static List<Listed> listed() {
        List<Listed> out = new ArrayList<>();
        try (var in = TetraExtraMaterials.class.getResourceAsStream("/legacyconnector/tetra-extra-materials.tsv")) {
            if (in == null) return out;
            for (String line : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\\R")) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] f = line.split("\t");
                ResourceLocation id = ResourceLocation.tryParse(f[0].trim());
                if (id == null || f.length < 4 || !TEMPLATES.containsKey(f[1].trim())) continue;
                int method = switch (f[2].trim()) {
                    case "machine" -> 1;
                    case "ritual" -> 2;
                    default -> 0; // drop, craft
                };
                out.add(new Listed(id, f[1].trim(), Math.max(0, Math.min(4, method + Integer.parseInt(f[3].trim())))));
            }
        } catch (java.io.IOException | RuntimeException e) {
            return out;
        }
        return out;
    }

    /** The listed hides, scales, fibres, bones and rods that are in the game, keyed by item name (one material per item). */
    static List<TetraMaterials.Entry> collect(Set<String> existingItems, Set<String> taken) {
        Map<String, Metal> found = new TreeMap<>();
        Map<String, Template> kinds = new TreeMap<>();
        for (Listed l : listed()) {
            if (!BuiltInRegistries.ITEM.containsKey(l.item()) || existingItems.contains(l.item().toString())) continue;
            Item item = BuiltInRegistries.ITEM.get(l.item());
            Template t = TEMPLATES.get(l.category());
            ItemStack stack;
            try {
                stack = new ItemStack(item);
            } catch (RuntimeException | LinkageError e) {
                continue;
            }
            String path = l.item().getPath().toLowerCase(Locale.ROOT);
            String name = taken.contains(path) || found.containsKey(path) ? l.item().getNamespace() + "_" + path : path;
            if (taken.contains(name) || found.containsKey(name)) continue;
            Metal m = MetalCatalog.metal(found, name, false);
            if (m == null) continue;
            m.items.add(item);
            kinds.put(name, t);
            int bonus = Math.max(l.tier(), rarityBonus(stack));
            // harvest level here only carries the tier (0 plain .. 4 end of a long chain) to material()
            String step = bonus == 0 ? "wood" : bonus == 1 ? "stone" : bonus == 2 ? "iron" : bonus == 3 ? "diamond" : "netherite";
            m.stats = new MetalCatalog.Stats(Math.round(t.durability * factor(bonus)), 0.0F, 0.0F, 15, step,
                    t.source + (bonus > 0 ? ", tier " + bonus : ""));
        }
        List<TetraMaterials.Entry> out = new ArrayList<>();
        for (Metal m : found.values()) out.add(new TetraMaterials.Entry(m, kinds.get(m.name).category));
        return out;
    }

    private static int rarityBonus(ItemStack stack) {
        Rarity r = stack.getRarity();
        return r == Rarity.EPIC ? 3 : r == Rarity.RARE ? 2 : r == Rarity.UNCOMMON ? 1 : 0;
    }

    /** Durability multiplier by tier: Tetra's phantom membrane and dragon sinew (1150) are about 5.75 times string. */
    private static float factor(int bonus) {
        return switch (bonus) {
            case 1 -> 1.75F;
            case 2 -> 3.0F;
            case 3 -> 5.5F;
            case 4 -> 7.5F;
            default -> 1.0F;
        };
    }

    static JsonObject material(TetraMaterials.Entry e) {
        Metal m = e.m();
        Template t = TEMPLATES.get(e.category());
        int bonus = m.stats.harvestLevel();
        JsonObject o = new JsonObject();
        o.addProperty("key", m.name);
        o.addProperty("category", t.category);
        o.addProperty("primary", t.primary + 0.5F * bonus);
        o.addProperty("secondary", t.secondary + 0.2F * bonus);
        o.addProperty("tertiary", t.tertiary + 0.5F * bonus);
        o.addProperty("durability", m.stats.uses());
        o.addProperty("integrityCost", bonus >= 4 ? 3 : bonus >= 2 ? 2 : 1);
        o.addProperty("integrityGain", t.integrityGain + bonus);
        o.addProperty("magicCapacity", t.magic - 2 * bonus);
        if (t.toolLevel == null) {
            o.addProperty("toolLevel", 0);
            o.addProperty("toolEfficiency", 0);
        } else {
            o.addProperty("toolLevel", "minecraft:" + (bonus >= 4 ? "diamond" : bonus >= 2 ? "iron" : t.toolLevel));
            o.addProperty("toolEfficiency", t.efficiency + bonus);
        }
        JsonObject tints = new JsonObject();
        String hex = String.format(Locale.ROOT, "%06x", (m.color == null ? 0x808080 : m.color) & 0xFFFFFF);
        tints.addProperty("glyph", hex);
        tints.addProperty("texture", hex);
        o.add("tints", tints);
        JsonArray textures = new JsonArray();
        for (String s : t.textures) textures.add(s);
        o.add("textures", textures);
        JsonObject material = new JsonObject();
        JsonArray items = new JsonArray();
        for (Item i : m.items) items.add(BuiltInRegistries.ITEM.getKey(i).toString());
        material.add("items", items);
        o.add("material", material);
        JsonObject required = new JsonObject();
        required.addProperty(t.requiredTool, "minecraft:" + (bonus >= 4 ? "diamond" : bonus >= 2 ? "iron" : t.requiredLevel));
        o.add("requiredTools", required);
        return o;
    }
}
