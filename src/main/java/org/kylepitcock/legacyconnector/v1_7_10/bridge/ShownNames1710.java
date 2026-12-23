package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import java.util.function.Predicate;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.util.StatCollector;
import net.minecraft.locale.Language;
import org.kylepitcock.legacyconnector.core.pack.GeneratedTranslations;

/**
 * The translation key 1.7.10 showed a stack's name by: {@code getItemStackDisplayName} translated {@code getUnlocalizedNameInefficiently(stack) + ".name"},
 * not {@code getUnlocalizedName}. Mods put their lang prefix there ({@code tile.flower2} shown as {@code tile.mod:flower2}), and the bare key can be one of
 * the game's own, whose text is another block's.
 */
public final class ShownNames1710 {
    private ShownNames1710() {}

    /** The key, or null when the stack has no name. What the item throws is passed on. */
    public static String key(Item item, ItemStack stack) {
        String name = item.getUnlocalizedName(stack);
        if (name == null || name.isEmpty()) return null;
        return choose(name, item.getUnlocalizedNameInefficiently(stack), StatCollector.translateToLocal(name),
                k -> Language.getInstance().has(k) || GeneratedTranslations.get("en_US", k) != null);
    }

    /**
     * @param shown what {@code getUnlocalizedNameInefficiently} gave
     * @param translated the translated {@code name}: what the game's own {@code getUnlocalizedNameInefficiently} gives. The layer's lang tables also hold
     * keys without {@code .name}, so it can be a finished text here, which is no key
     */
    static String choose(String name, String shown, String translated, Predicate<String> hasText) {
        String plain = name + ".name";
        if (shown == null || shown.isEmpty() || shown.equals(name) || shown.equals(translated)) return plain;
        String key = shown + ".name";
        return hasText.test(key) || !hasText.test(plain) ? key : plain;
    }
}
