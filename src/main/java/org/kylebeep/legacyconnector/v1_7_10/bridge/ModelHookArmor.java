package org.kylebeep.legacyconnector.v1_7_10.bridge;

import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/**
 * What a coremod's hook in the biped model or the first person arm reads as worn armor. Such hooks tell the armor they can pose and draw over from the rest by name (the five
 * vanilla materials, the mod's own suits), and leave the whole player alone in anything else. A piece 1.7.10 did not have (netherite, an elytra, armor of a
 * modern or 1.12.2 mod) is on nobody's list, so wearing one switched the mod's poses off, and an arm hook
 * that says it draws the arm itself drew none. While such a hook runs, it reads as the diamond piece of its
 * slot. Pieces of other 1.7.10 mods stay what they are: 1.7.10 had them, and the mod's own answer for them counts.
 */
public final class ModelHookArmor {
    /** The thread that runs a model hook (the render thread), else null. The server thread of a singleplayer world must go on seeing the real stacks. */
    private static volatile Thread running;

    private ModelHookArmor() {}

    /** Runs a hook that poses or draws the player. */
    static void during(Runnable hooks) {
        Thread before = running;
        running = Thread.currentThread();
        try {
            hooks.run();
        } finally {
            running = before;
        }
    }

    /** The stack worn in the armor slot (0 boots .. 3 helmet) as the code that asks may see it. */
    public static ItemStack seen(ItemStack worn, int slot) {
        if (running == null || worn == null || running != Thread.currentThread()) return worn;
        Item item = worn.getItem();
        if (item == null || item.mcc$vanilla == null || item.mcc$vanilla.legacyId() >= 0) return worn;
        Item known = switch (slot) {
            case 0 -> Items.diamond_boots;
            case 1 -> Items.diamond_leggings;
            case 2 -> Items.diamond_chestplate;
            case 3 -> Items.diamond_helmet;
            default -> null;
        };
        return known == null ? worn : new ItemStack(known);
    }
}
