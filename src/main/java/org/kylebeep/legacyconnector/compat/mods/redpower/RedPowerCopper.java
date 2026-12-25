package org.kylebeep.legacyconnector.compat.mods.redpower;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraftforge.oredict.OreDictionary;
import net.minecraft.core.registries.BuiltInRegistries;
import org.kylebeep.legacyconnector.v1_6_4.bridge.VanillaReplacements;

/**
 * RedPower 2's 1.2.5 build names its own copper ingot in crafting and Alloy Furnace recipes: no vanilla copper existed and it used no ore
 * dictionary for them. The mod's 1.4.7 build asks the ore dictionary for any {@code ingotCopper}, so the vanilla ingot works there; this
 * does the same for 1.2.5, and in the Alloy Furnace for each of the mod's metals. Mod specific on purpose: only ingots of the 1.2.5 package
 * {@code eloraam.} are looked at.
 */
public final class RedPowerCopper {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/Recipes");
    private static boolean done;

    private RedPowerCopper() {}

    /** Before the recipes are generated. */
    public static synchronized void register() {
        if (done) return;
        try {
            for (ItemStack copper : OreDictionary.getOres("ingotCopper")) {
                if (copper.getItem() == null || !copper.getItem().getClass().getName().startsWith("eloraam.")) continue;
                done = true;
                var modern = copper.mcc$modern();
                VanillaReplacements.standIn(BuiltInRegistries.ITEM.getKey(modern.getItem()).toString(), "minecraft:copper_ingot");
                return;
            }
        } catch (RuntimeException | LinkageError e) {
            LOG.debug("RedPower 1.2.5 copper: {}", e.toString());
        }
    }

    private record Pair(Item wanted, int damage, Item have, int haveDamage) {}

    private static final java.util.Map<Pair, Boolean> SAME = new java.util.concurrent.ConcurrentHashMap<>();
    private static volatile long stamp;

    /**
     * The Alloy Furnace's question whether an input is a recipe's ingredient ({@code CraftLib.getAlloyResult}, redirected by the loader's {@code
     * RedPowerAlloys}): the same item, or for a metal of the mod an ingot of the same metal from the game or another mod. A furnace asks every tick, so
     * an answer is kept until the ore dictionary or the tags change.
     */
    public static boolean sameMetal(ItemStack have, ItemStack wanted) {
        if (have == null || wanted == null) return false;
        if (have.isItemEqual(wanted)) return true;
        if (have.getItem() == null || wanted.getItem() == null || !wanted.getItem().getClass().getName().startsWith("eloraam.")) return false;
        long now = OreDictionary.mcc$stamp();
        if (now != stamp) {
            SAME.clear();
            stamp = now;
        }
        return SAME.computeIfAbsent(new Pair(wanted.getItem(), wanted.getItemDamage(), have.getItem(), have.getItemDamage()), k -> {
            for (ItemStack other : sameMetal(wanted)) if (OreDictionary.itemMatches(other, have, false)) return true;
            return false;
        });
    }

    /** The ingots of the same metal as this one of the mod's, this one included; empty for anything else. */
    static List<ItemStack> sameMetal(ItemStack ingot) {
        List<ItemStack> out = new ArrayList<>();
        try {
            for (int id : OreDictionary.getOreIDs(ingot)) {
                String name = OreDictionary.getOreName(id);
                if (name != null && name.startsWith("ingot")) out.addAll(OreDictionary.getOres(name));
            }
        } catch (RuntimeException | LinkageError e) {
            LOG.debug("RedPower 1.2.5 metal: {}", e.toString());
        }
        return out;
    }
}
