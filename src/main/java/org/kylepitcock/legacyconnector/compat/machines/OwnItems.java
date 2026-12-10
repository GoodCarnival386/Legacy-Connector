package org.kylepitcock.legacyconnector.compat.machines;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import legacyconnector.v1_7_10.cpw.mods.fml.common.registry.GameRegistry;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraftforge.oredict.OreDictionary;

/**
 * A recipe one machine hands another makes the receiving mod's own items: a grinder taught to crush another mod's ore gives its own dust
 * (or flakes), not the first registered mod's. The receiving mod is the one whose items the machine's own recipes make most (vanilla aside);
 * an output is swapped for that mod's item under one of its ore dictionary names, with the same count. Inputs stay as they are, so the
 * machine still takes every mod's ores; vanilla items and outputs the mod has no counterpart of stay too.
 */
public final class OwnItems {
    private OwnItems() {}

    /** The mod (lower case) that owns most of these outputs, vanilla left out; null when none is known. */
    static String home(List<ItemStack> outputs) {
        Map<String, Integer> counts = new HashMap<>();
        for (ItemStack s : outputs) {
            String owner = owner(s);
            if (owner != null && !owner.equals("minecraft")) counts.merge(owner, 1, Integer::sum);
        }
        String best = null;
        int most = 0;
        for (var e : counts.entrySet()) {
            if (e.getValue() > most) {
                most = e.getValue();
                best = e.getKey();
            }
        }
        return best;
    }

    /** {@code s}, or the home mod's own item of the same ore dictionary entry with the same count. */
    public static ItemStack fit(ItemStack s, String home) {
        if (s == null || s.getItem() == null || home == null) return s;
        String own = owner(s);
        if (own == null || own.equals(home) || own.equals("minecraft")) return s;
        try {
            for (int id : OreDictionary.getOreIDs(s)) {
                for (ItemStack candidate : OreDictionary.getOres(OreDictionary.getOreName(id))) {
                    if (candidate == null || candidate.getItem() == null || !home.equals(owner(candidate))) continue;
                    ItemStack out = candidate.getItemDamage() == OreDictionary.WILDCARD_VALUE
                            ? new ItemStack(candidate.getItem(), 1, 0) : candidate.copy();
                    ItemStack.mcc$set$stackSize(out, ItemStack.mcc$get$stackSize(s));
                    return out;
                }
            }
        } catch (RuntimeException | LinkageError e) {
            // keep the original
        }
        return s;
    }

    /** The mod (lower case) that registered the stack's item, or null. */
    public static String owner(ItemStack s) {
        if (s == null || s.getItem() == null) return null;
        try {
            var id = GameRegistry.findUniqueIdentifierFor(s.getItem());
            return id == null || id.modId == null ? null : id.modId.toLowerCase(Locale.ROOT);
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }
}
