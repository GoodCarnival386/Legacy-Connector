package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.lang.reflect.Method;
import java.util.Optional;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Forge's {@code IForgeItem.getDefaultTooltipHideFlags(stack)}: the parts of the tooltip an item's stacks without a {@code HideFlags} tag of their own
 * leave out. 1.21.1 keeps that in each component and has no per-item answer, so a hosted item's override is asked where a part is added
 * ({@code ItemStackDefaultHideFlags1201Mixin}; the attribute lines through NeoForge's event).
 */
public final class TooltipHideFlags1201 {
    public static final int ENCHANTMENTS = 1, MODIFIERS = 2, UNBREAKABLE = 4, ADDITIONAL = 32, DYE = 64, TRIM = 128;

    private static final ClassValue<Optional<Method>> OVERRIDE = new ClassValue<>() {
        @Override
        protected Optional<Method> computeValue(Class<?> type) {
            return Optional.ofNullable(ShareTags1201.hosted(type, int.class, "getDefaultTooltipHideFlags", ItemStack.class));
        }
    };

    private TooltipHideFlags1201() {}

    /** {@code item.getDefaultTooltipHideFlags(stack)}: the item's own, else none. */
    public static int getDefaultTooltipHideFlags(Item item, ItemStack stack) {
        Method own = OVERRIDE.get(item.getClass()).orElse(null);
        if (own == null) return 0;
        try {
            return (int) own.invoke(item, stack);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return 0;
        }
    }

    /** Whether the item's default hides the part {@code bit} of this stack's tooltip. */
    public static boolean hides(ItemStack stack, int bit) {
        if (stack.isEmpty() || OVERRIDE.get(stack.getItem().getClass()).isEmpty()) return false;
        // the stack's own HideFlags stand instead of the default (they are already in its components)
        return ItemTagKeys.HideFlagsKey.of(stack) == 0 && (getDefaultTooltipHideFlags(stack.getItem(), stack) & bit) != 0;
    }

    /** Whether the default hides the lines of a component ({@code ItemStack.addToTooltip}). */
    public static boolean hides(ItemStack stack, DataComponentType<?> part) {
        int bit = part == DataComponents.ENCHANTMENTS ? ENCHANTMENTS : part == DataComponents.UNBREAKABLE ? UNBREAKABLE
                : part == DataComponents.STORED_ENCHANTMENTS ? ADDITIONAL : part == DataComponents.DYED_COLOR ? DYE : part == DataComponents.TRIM ? TRIM : 0;
        return bit != 0 && hides(stack, bit);
    }
}
