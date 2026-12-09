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
import java.util.regex.Pattern;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import org.kylepitcock.legacyconnector.compat.MetalCatalog;
import org.kylepitcock.legacyconnector.compat.MetalCatalog.Metal;

/**
 * Tetra materials for every mod's hides, scales, fibres, bones and rods (the materials of Tetra's handles, bindings, straps, grips and bone
 * heads; Tetranomicon's categories for other mods' items), found by item name
 * as a Tetra add-on data pack would list them: {@code *_leather}, {@code *_hide}, {@code *_pelt}, {@code *_fur} (skin);
 * {@code *_scale}, {@code *_scute}, {@code *_chitin}, {@code *_carapace} (scale); {@code *_string}, {@code *_twine}, {@code *_thread},
 * {@code *_fiber}, {@code *_rope}, {@code *_sinew}, {@code *_silk}, {@code *_yarn}, {@code *_vine} (fibre); {@code *_bone}, {@code *_horn},
 * {@code *_tusk}, {@code *_tooth}, {@code *_fang}, {@code *_claw} (bone); {@code *_rod} (rod). Their stats are Tetra's own leather, turtle
 * scute and string, scaled by the item's rarity (an epic dragon scale is worth more than a common lizard hide, as Tetra's phantom membrane and
 * dragon sinew are worth more than string). Blocks, armor and single-stack items (tools) are never materials.
 */
final class TetraExtraMaterials {
    private TetraExtraMaterials() {}

    /** One category's base material (Tetra's own of that category) and how it is recognised. */
    record Template(String category, Pattern words, float primary, float secondary, float tertiary, int durability, int integrityGain,
                    int magic, String toolLevel, float efficiency, String requiredTool, String requiredLevel, String[] textures, String source) {}

    /** In match order: a "bone_scale" is a scale, a "horn_string" a fibre. */
    static final Map<String, Template> TEMPLATES = new LinkedHashMap<>();

    static {
        add(new Template("scale", Pattern.compile("(^|_)(scale|scales|scute|scutes|chitin|carapace|plate_scale)$"), 3.8F, 1.5F, 3.0F, 220, 4, 88,
                null, 0.0F, "cut", "gold", new String[] {"scale", "skin", "crude", "default"}, "like Tetra's turtle scute"));
        add(new Template("skin", Pattern.compile("(^|_)(leather|hide|hides|pelt|pelts|fur|skin)$"), 3.0F, 2.0F, 4.5F, 198, 4, 90,
                null, 0.0F, "cut", "gold", new String[] {"skin", "crude", "default"}, "like Tetra's leather"));
        add(new Template("fibre", Pattern.compile("(^|_)(string|twine|thread|fiber|fibre|fibers|fibres|rope|sinew|silk|yarn|cord|vine|vines)$"), 1.0F,
                0.8F, 3.0F, 200, 3, 90, null, 0.0F, "cut", "wood", new String[] {"crude", "default"}, "like Tetra's string"));
        // Tetranomicon's horns, teeth and tusks are bone materials: Tetra's bone (stone level, mines)
        add(new Template("bone", Pattern.compile("(^|_)(bone|bones|horn|horns|tusk|tusks|tooth|teeth|fang|fangs|claw|claws|antler|antlers|talon|talons)$"),
                5.0F, 1.9F, 4.5F, 120, 5, 108, "stone", 4.5F, "hammer_dig", "wood", new String[] {"bone", "crude"}, "like Tetra's bone"));
        // rods (handles): between Tetra's stick and blaze rod
        add(new Template("rod", Pattern.compile("(^|_)(rod|rods)$"), 3.5F, 0.5F, 3.0F, 111, 5, 100, null, 0.0F, "hammer_dig", "wood",
                new String[] {"crude", "default"}, "like Tetra's blaze rod"));
    }

    private static void add(Template t) {
        TEMPLATES.put(t.category, t);
    }

    /** The hides, scales and fibres of every mod, keyed by item name (one material per name, all mods' items of that name). */
    static List<TetraMaterials.Entry> collect(Set<String> existingItems, Set<String> taken) {
        Map<String, Metal> found = new TreeMap<>();
        Map<String, Template> kinds = new TreeMap<>();
        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (id.getNamespace().equals("minecraft") || existingItems.contains(id.toString())) continue;
            if (item instanceof BlockItem || item instanceof ArmorItem) continue;
            ItemStack stack;
            try {
                stack = new ItemStack(item);
                if (stack.getMaxStackSize() <= 1) continue;
            } catch (RuntimeException | LinkageError e) {
                continue;
            }
            String path = id.getPath().toLowerCase(Locale.ROOT);
            Template t = null;
            for (Template c : TEMPLATES.values()) {
                if (c.words.matcher(path).find()) {
                    t = c;
                    break;
                }
            }
            if (t == null) continue;
            String name = taken.contains(path) ? id.getNamespace() + "_" + path : path;
            if (taken.contains(name)) continue;
            Metal m = MetalCatalog.metal(found, name, false);
            if (m == null) continue;
            m.items.add(item);
            kinds.put(name, t);
            int bonus = rarityBonus(stack);
            if (m.stats == null || bonus > m.stats.harvestLevel()) {
                // harvest level here only carries the rarity step (0 common .. 3 epic) to material()
                String step = bonus == 0 ? "wood" : bonus == 1 ? "stone" : bonus == 2 ? "iron" : "diamond";
                m.stats = new MetalCatalog.Stats(Math.round(t.durability * factor(bonus)), 0.0F, 0.0F, 15, step,
                        t.source + (bonus > 0 ? ", " + stack.getRarity().name().toLowerCase(Locale.ROOT) : ""));
            }
        }
        List<TetraMaterials.Entry> out = new ArrayList<>();
        for (Metal m : found.values()) out.add(new TetraMaterials.Entry(m, kinds.get(m.name).category));
        return out;
    }

    private static int rarityBonus(ItemStack stack) {
        Rarity r = stack.getRarity();
        return r == Rarity.EPIC ? 3 : r == Rarity.RARE ? 2 : r == Rarity.UNCOMMON ? 1 : 0;
    }

    /** Durability multiplier by rarity: Tetra's phantom membrane and dragon sinew (1150) are about 5.75 times string. */
    private static float factor(int bonus) {
        return switch (bonus) {
            case 1 -> 1.75F;
            case 2 -> 3.0F;
            case 3 -> 5.5F;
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
        o.addProperty("integrityCost", bonus >= 2 ? 2 : 1);
        o.addProperty("integrityGain", t.integrityGain + bonus);
        o.addProperty("magicCapacity", t.magic - 2 * bonus);
        if (t.toolLevel == null) {
            o.addProperty("toolLevel", 0);
            o.addProperty("toolEfficiency", 0);
        } else {
            o.addProperty("toolLevel", "minecraft:" + (bonus >= 2 ? "iron" : t.toolLevel));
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
        required.addProperty(t.requiredTool, "minecraft:" + (bonus >= 2 ? "iron" : t.requiredLevel));
        o.add("requiredTools", required);
        return o;
    }
}
