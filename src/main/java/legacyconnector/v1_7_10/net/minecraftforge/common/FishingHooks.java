package legacyconnector.v1_7_10.net.minecraftforge.common;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntityFishHook;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.stats.StatBase;
import legacyconnector.v1_7_10.net.minecraft.stats.StatList;
import legacyconnector.v1_7_10.net.minecraft.util.WeightedRandom;
import legacyconnector.v1_7_10.net.minecraft.util.WeightedRandomFishable;

/**
 * Forge 1.7.10 fishing loot lists. Additions are recorded and served to legacy code that draws from them
 * ({@link #getRandomFishable}), and modern fishing catches them too: {@code LegacyFishingLoot} swaps a catch for an
 * added entry of the same category with the share of the category's weight the entry had in 1.7.10.
 */
public class FishingHooks {
    public static final ArrayList<WeightedRandomFishable> junk = new ArrayList<>();
    public static final ArrayList<WeightedRandomFishable> treasure = new ArrayList<>();
    public static final ArrayList<WeightedRandomFishable> fish = new ArrayList<>();
    private static boolean defaults;
    /** Forge's own entries (vanilla's catches, which the modern loot tables already give). */
    private static final java.util.Set<WeightedRandomFishable> DEFAULTS = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());

    static {
        // mods read the lists themselves (they are public fields in Forge), so they hold Forge's entries from the start
        try {
            ensureDefaults();
        } catch (Throwable t) {
            junk.clear();
            treasure.clear();
            fish.clear();
            DEFAULTS.clear();
            defaults = false;
        }
    }

    @SuppressWarnings("unchecked")
    private static synchronized void ensureDefaults() {
        if (defaults) return;
        defaults = true;
        fish.addAll((List<WeightedRandomFishable>) EntityFishHook.FISH);
        junk.addAll((List<WeightedRandomFishable>) EntityFishHook.JUNK);
        treasure.addAll((List<WeightedRandomFishable>) EntityFishHook.VALUABLES);
        DEFAULTS.addAll(junk);
        DEFAULTS.addAll(treasure);
        DEFAULTS.addAll(fish);
    }

    /**
     * A catch of the category from the entries mods added, drawn with their share of the whole category's weight; null
     * when the vanilla catch stays (no additions, or the roll fell on Forge's own entries).
     */
    public static ItemStack mcc$rollAdded(FishableCategory category, Random rand) {
        List<WeightedRandomFishable> added = new ArrayList<>();
        int total = 0, addedWeight = 0;
        synchronized (FishingHooks.class) {
            for (WeightedRandomFishable w : category.list()) {
                total += w.itemWeight;
                if (!DEFAULTS.contains(w)) {
                    added.add(w);
                    addedWeight += w.itemWeight;
                }
            }
        }
        if (addedWeight <= 0 || rand.nextInt(total) >= addedWeight) return null;
        return ((WeightedRandomFishable) WeightedRandom.getRandomItem(rand, added, addedWeight)).getItemStack(rand);
    }

    public static ItemStack getRandomFishable(Random rand, float chance) {
        return getRandomFishable(rand, chance, 0, 0);
    }

    public static ItemStack getRandomFishable(Random rand, float chance, int luck, int speed) {
        ensureDefaults();
        FishableCategory category = getFishableCategory(chance, luck, speed);
        List<WeightedRandomFishable> list = category.list();
        synchronized (FishingHooks.class) {
            if (list.isEmpty()) return null;
            return ((WeightedRandomFishable) WeightedRandom.getRandomItem(rand, list)).getItemStack(rand);
        }
    }

    public static FishableCategory getFishableCategory(float chance, int luck, int speed) {
        float junkChance = clamp(0.1F - luck * 0.025F - speed * 0.01F);
        float treasureChance = clamp(0.05F + luck * 0.01F - speed * 0.01F);
        if (chance < junkChance) return FishableCategory.JUNK;
        if (chance < junkChance + treasureChance) return FishableCategory.TREASURE;
        return FishableCategory.FISH;
    }

    private static float clamp(float f) {
        return f < 0.0F ? 0.0F : Math.min(f, 1.0F);
    }

    public static synchronized void removeJunk(ItemStack stack) {
        ensureDefaults();
        remove(junk, stack);
    }

    public static synchronized void addJunk(WeightedRandomFishable entry) {
        ensureDefaults();
        junk.add(entry);
    }

    public static synchronized void removeTreasure(ItemStack stack) {
        ensureDefaults();
        remove(treasure, stack);
    }

    public static synchronized void addTreasure(WeightedRandomFishable entry) {
        ensureDefaults();
        treasure.add(entry);
    }

    public static synchronized void removeFish(ItemStack stack) {
        ensureDefaults();
        remove(fish, stack);
    }

    public static synchronized void addFish(WeightedRandomFishable entry) {
        ensureDefaults();
        fish.add(entry);
    }

    /** Keeps the entries the predicate accepts and removes the others, as Forge did. */
    public static synchronized void removeJunk(com.google.common.base.Predicate<WeightedRandomFishable> filter) {
        ensureDefaults();
        keepIf(junk, filter);
    }

    public static synchronized void removeTreasure(com.google.common.base.Predicate<WeightedRandomFishable> filter) {
        ensureDefaults();
        keepIf(treasure, filter);
    }

    public static synchronized void removeFish(com.google.common.base.Predicate<WeightedRandomFishable> filter) {
        ensureDefaults();
        keepIf(fish, filter);
    }

    private static void keepIf(List<WeightedRandomFishable> list, com.google.common.base.Predicate<WeightedRandomFishable> filter) {
        list.removeIf(w -> !filter.apply(w));
    }

    private static void remove(List<WeightedRandomFishable> list, ItemStack stack) {
        for (Iterator<WeightedRandomFishable> it = list.iterator(); it.hasNext();) {
            WeightedRandomFishable w = it.next();
            ItemStack s = w.getItemStack(new Random(0));
            if (ItemStack.areItemStacksEqual(s, stack) || s != null && stack != null && s.getItem() == stack.getItem() && s.getItemDamage() == stack.getItemDamage()) {
                it.remove();
            }
        }
    }

    public enum FishableCategory {
        JUNK(null),
        TREASURE(null),
        FISH(StatList.fishCaughtStat);

        public final StatBase stat;

        FishableCategory(StatBase stat) {
            this.stat = stat;
        }

        List<WeightedRandomFishable> list() {
            ensureDefaults();
            return switch (this) {
                case JUNK -> junk;
                case TREASURE -> treasure;
                case FISH -> fish;
            };
        }
    }
}
