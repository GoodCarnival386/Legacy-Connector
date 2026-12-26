package org.kylebeep.legacyconnector.v1_7_10.client;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * The name above the hotbar. 1.7.10 drew it straight for every item ({@code GuiIngameForge.renderToolHightlight}), the game now tilts the name of a renamed one.
 * A mod that shows more than the item's own name there renames the stack before the HUD is drawn and takes the name away after it (a prefix for an
 * item's modifiers). That is no name a player gave, so it stays straight; the tilt of really renamed items is the game's own and stays.
 */
final class HeldNames1710 {
    private HeldNames1710() {}

    /** The name the stack has before the mods' handlers run; null for none. */
    static Component before(ItemStack held) {
        return held == null ? null : held.get(DataComponents.CUSTOM_NAME);
    }

    /** After the handlers: a name the stack only got from them is drawn straight. */
    static void after(ItemStack held, Component before) {
        if (held == null || before != null) return;
        Component given = held.get(DataComponents.CUSTOM_NAME);
        if (given != null) held.set(DataComponents.CUSTOM_NAME, given.copy().withStyle(style -> style.withItalic(false)));
    }
}
