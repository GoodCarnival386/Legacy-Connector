package org.kylepitcock.legacyconnector.compat.tetra;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.Locale;
import org.kylepitcock.legacyconnector.compat.MetalCatalog;

/**
 * Puts a generated material on Tetra's scale and gives it a trait, by rules on the metal's own stats (and a few words of its name, which any
 * mod's metal may carry): no table of particular metals or mods.
 *
 * <p>Rebalance: a metal's numbers come from its own mod's scale (Tinkers' durabilities, energy tools' "unbreakable", fast nether metals), so
 * each is clamped around Tetra's own material of the same tool level (iron 5 damage / 250 uses / speed 6, diamond 6 / 1561 / 8, netherite
 * 7.24 / 2031 / 9; stones: Tetra's stone, blackstone, obsidian): durability between half and one and a half times it, damage and speed
 * within a band around it.
 *
 * <p>Traits, from the effects and improvements Tetra's own materials use, the first rule that fits:
 * <ul>
 * <li>"ender" in the name: Ender Reverb (struck targets are teleported about), stronger from diamond level.</li>
 * <li>a fire word (blaze, fire, flame, infern, lava, magma, molten, nether): Fiery Self.</li>
 * <li>enchantability 18 or more (precious, magical metals): Intuit, 2 from 25.</li>
 * <li>speed well above its level (2 or more over Tetra's): Critical Strike.</li>
 * <li>durability well above its level (1.2 times or more): Stabilizing.</li>
 * <li>a soft metal (below iron's durability at iron level or under): Workable.</li>
 * </ul>
 */
final class TetraTuning {
    private TetraTuning() {}

    private record Anchor(float damage, int uses, float speed) {}

    private static Anchor anchor(String category, String level) {
        // Tetra's stones: stone 4 / 131 / 4, blackstone (iron) 4.5 / 500 / 5, obsidian (diamond) 6 / 580 / 9
        if (category.equals("stone")) return switch (level) {
            case "wood", "gold", "stone" -> new Anchor(4.0F, 131, 4.0F);
            case "iron" -> new Anchor(4.5F, 500, 5.0F);
            case "diamond" -> new Anchor(6.0F, 580, 9.0F);
            default -> new Anchor(7.0F, 800, 10.0F);
        };
        return switch (level) {
            case "wood", "gold" -> new Anchor(3.0F, 59, 4.0F);
            case "stone" -> new Anchor(4.0F, 131, 4.0F);
            case "iron" -> new Anchor(5.0F, 250, 6.0F);
            case "diamond" -> new Anchor(6.0F, 1561, 8.0F);
            default -> new Anchor(7.24F, 2031, 9.0F);
        };
    }

    /** Rebalances the generated material and adds its trait. */
    static void apply(String name, MetalCatalog.Stats s, String category, JsonObject o) {
        Anchor a = anchor(category, s.level());
        int uses = Math.round(clamp(s.uses(), a.uses * 0.5F, a.uses * 1.5F));
        float damage = clamp(s.damage() + 3.0F, a.damage - 1.5F, a.damage + 1.0F);
        float speed = clamp(s.speed(), a.speed - 2.0F, a.speed + 6.0F);
        o.addProperty("primary", round(damage));
        o.addProperty("durability", Math.max(1, uses));
        o.addProperty("toolEfficiency", round(speed));

        String n = name.toLowerCase(Locale.ROOT);
        boolean high = s.level().equals("diamond") || s.level().equals("netherite");
        if (n.contains("ender")) {
            effect(o, "enderReverb", high ? 6 : 4, 0.3F);
        } else if (n.matches(".*(blaze|fire|flame|infern|lava|magma|molten|nether).*")) {
            effect(o, "fierySelf", high ? 3 : 2, 0.1F);
        } else if (s.enchantability() >= 18) {
            JsonObject e = new JsonObject();
            e.addProperty("intuit", s.enchantability() >= 25 ? 2 : 1);
            o.add("effects", e);
        } else if (s.speed() >= a.speed + 2.0F) {
            effect(o, "criticalStrike", high ? 20 : 10, high ? 2.0F : 1.5F);
        } else if (s.uses() >= a.uses * 1.2F) {
            JsonObject e = new JsonObject();
            e.addProperty("stabilizing", high ? 15 : 10);
            o.add("effects", e);
        } else if (s.uses() < 250 && !high) {
            JsonObject i = new JsonObject();
            i.addProperty("workable", 1);
            o.add("improvements", i);
        }
    }

    private static void effect(JsonObject o, String key, float level, float strength) {
        JsonObject e = new JsonObject();
        JsonArray pair = new JsonArray();
        pair.add(level);
        pair.add(strength);
        e.add(key, pair);
        o.add("effects", e);
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static float round(float v) {
        return Math.round(v * 100.0F) / 100.0F;
    }
}
