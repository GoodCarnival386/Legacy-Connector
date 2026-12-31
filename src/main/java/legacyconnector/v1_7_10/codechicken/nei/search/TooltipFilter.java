package legacyconnector.v1_7_10.codechicken.nei.search;

import java.util.List;
import java.util.regex.Pattern;
import legacyconnector.v1_7_10.codechicken.nei.ItemStackMap;
import legacyconnector.v1_7_10.codechicken.nei.api.ItemFilter;
import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.util.EnumChatFormatting;

/** Finds items by the lines of their tooltip below the name. The text of an item is kept until {@link #clearCache}. */
public class TooltipFilter implements ItemFilter {
    private static final ItemStackMap<String> TEXTS = new ItemStackMap<>();
    private final Pattern pattern;

    public TooltipFilter(Pattern pattern) {
        this.pattern = pattern;
    }

    @Override
    public boolean matches(ItemStack stack) {
        return pattern.matcher(getSearchTooltip(stack)).find();
    }

    public static void clearCache() {
        synchronized (TEXTS) {
            TEXTS.clear();
        }
    }

    public static void putItem(ItemStack stack) {
        String text = tooltip(stack.copy());
        synchronized (TEXTS) {
            TEXTS.put(stack, text);
        }
    }

    public static String getSearchTooltip(ItemStack stack) {
        String text;
        synchronized (TEXTS) {
            text = TEXTS.get(stack);
        }
        if (text == null) {
            text = tooltip(stack.copy());
            synchronized (TEXTS) {
                TEXTS.put(stack, text);
            }
        }
        return text;
    }

    private static String tooltip(ItemStack stack) {
        try {
            List<String> lines = stack.getTooltip(Minecraft.mcc$get$thePlayer(Minecraft.getMinecraft()), false);
            return lines.size() > 1 ? EnumChatFormatting.getTextWithoutFormattingCodes(String.join("\n", lines.subList(1, lines.size()))) : "";
        } catch (Throwable t) { // a mod's tooltip that fails is one that says nothing
            return "";
        }
    }
}
