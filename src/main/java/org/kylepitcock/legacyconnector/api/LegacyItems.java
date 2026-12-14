package org.kylepitcock.legacyconnector.api;

import java.util.Optional;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.kylepitcock.legacyconnector.api.internal.Convert;

/**
 * Item stack conversion between modern and legacy stacks. A legacy stack is an opaque {@code Object}: an instance of the
 * legacy version's own {@code net.minecraft.item.ItemStack}. Use it with {@link LegacyAccess} (e.g. as an argument of a legacy mod's
 * API) or hand it back to {@link #fromLegacy(Object)}.
 *
 * <p>Modern items that did not exist in the legacy version (copper ingot, amethyst shard) get a legacy stand-in item with a stable
 * identity: the same modern item always converts to the same legacy item and damage, so a legacy mod can key data by it
 * (Thaumcraft's aspects, ore dictionary entries, recipes).
 */
public final class LegacyItems {
    private LegacyItems() {}

    /**
     * The legacy stack for a modern one: its item, count, damage (metadata) and tag. Empty stacks convert to {@code null} for 1.7.10
     * (where an empty stack is {@code null}) and to {@code ItemStack.EMPTY} for 1.12.2. For 1.7.10 the result is a live view of the
     * modern stack (changes to the count or damage reach it); copy the modern stack first if that is unwanted.
     */
    public static Object toLegacy(ItemStack modern, LegacyVersion version) {
        return Convert.itemToLegacy(modern, version);
    }

    /** The modern stack for a legacy one ({@code null} or an empty legacy stack give {@link ItemStack#EMPTY}). A copy for 1.12.2, the backing stack for 1.7.10 views. */
    public static ItemStack fromLegacy(Object legacyStack) {
        return Convert.itemFromLegacy(legacyStack);
    }

    /**
     * The main-hand stack {@code player} started the block break of this tick with, or empty: when the break used the tool up, the stack in
     * the hand is already empty while the block's drop code runs, and legacy drop code asked the hand. API 0.5.
     */
    public static ItemStack breakingTool(Player player) {
        return org.kylepitcock.legacyconnector.api.internal.Hosting.breakingTool(player);
    }

    /**
     * The modern attack speed the layer gives a legacy weapon or tool (attacks per second; 1.7.10 had no cooldown), or NaN when it gives
     * none: not a legacy item of the 1.7.10 family, or modern combat for legacy items is off ({@code items.modernCombat}). API 0.5.
     */
    public static double attackSpeed(Object legacyItem) {
        return org.kylepitcock.legacyconnector.api.internal.Hosting.attackSpeed(legacyItem);
    }

    /**
     * The Forge ore dictionary name (1.7.10 and 1.12.2, and the older versions on the 1.7.10 shim) that stands for a common item
     * tag: {@code c:nuggets/copper} gives {@code nuggetCopper}, {@code c:ingots/iron} {@code ingotIron}. Empty when the tag follows no
     * convention the layer maps. A legacy recipe API that takes ore names (a {@code String} ingredient) then matches the tag's items,
     * since the layer's ore dictionary answers such names from the tag. Added in API 0.3.
     */
    public static Optional<String> oreName(TagKey<Item> tag) {
        return Optional.ofNullable(org.kylepitcock.legacyconnector.v1_7_10.bridge.OreDictBridge.oreNameFor(tag.location()));
    }
}
