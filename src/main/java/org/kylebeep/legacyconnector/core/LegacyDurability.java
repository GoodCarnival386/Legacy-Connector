package org.kylebeep.legacyconnector.core;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;

/**
 * Item durability across the version boundary. Up to 1.12.2 a stack broke once its damage went past the maximum (maximum + 1 uses); a modern stack
 * breaks on reaching it and clamps damage there, so a legacy item's modern durability is one higher than the number the mod states.
 */
public final class LegacyDurability {
    /**
     * The maximum of a stack its item gives none (0 or less): up to 1.12.2 such a stack could not be damaged and never broke, while the modern game
     * breaks a stack whose damage reaches the maximum. Not {@code Integer.MAX_VALUE}: the crafting grid, the grindstone and the anvil add two maxima
     * and multiply one by up to 12.
     */
    public static final int UNBREAKING = 1 << 27;

    private LegacyDurability() {
    }

    /** The damage a use does to a stack of this maximum: none to one that never wears out. */
    public static int wear(int modernMax, int amount) {
        return modernMax == UNBREAKING ? 0 : amount;
    }

    /**
     * The advanced tooltip's "Durability: x / y" of a legacy item's stack in the numbers its version showed. {@code oneMore}: the stack's maximum is one
     * higher than the mod's ({@link #modern}); false where it is the mod's own number. A stack its item gives no maximum had no such line.
     */
    public static void tooltipLine(List<Component> lines, ItemStack stack, boolean oneMore) {
        for (int i = 0; i < lines.size(); i++) {
            if (!(lines.get(i).getContents() instanceof TranslatableContents t) || !"item.durability".equals(t.getKey())) continue;
            int max = stack.getMaxDamage();
            if (max == UNBREAKING) {
                lines.remove(i--);
            } else if (oneMore) {
                lines.set(i, Component.translatable("item.durability", max - 1 - stack.getDamageValue(), max - 1).withStyle(lines.get(i).getStyle()));
            }
        }
    }

    public static int modern(int legacyMax) {
        return legacyMax > 0 && legacyMax < Integer.MAX_VALUE ? legacyMax + 1 : legacyMax;
    }
}
