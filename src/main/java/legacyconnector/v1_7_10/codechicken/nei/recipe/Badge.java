package legacyconnector.v1_7_10.codechicken.nei.recipe;

import java.util.Arrays;
import java.util.List;
import legacyconnector.v1_7_10.codechicken.lib.vec.Rectangle4i;
import legacyconnector.v1_7_10.codechicken.nei.NEIClientUtils;
import legacyconnector.v1_7_10.net.minecraft.util.EnumChatFormatting;

/** A short text over a slot of a recipe (the chance of a by-product, an item that is not used up) with lines for the slot's tooltip. */
public class Badge {
    protected final String text;
    protected final List<String> tooltip;
    protected int badgeTextColor = 0xFDD835;
    protected boolean shadow;
    protected NEIClientUtils.Alignment alignment = NEIClientUtils.Alignment.TopLeft;

    public Badge(String text, String... tooltip) {
        this.text = text;
        this.tooltip = Arrays.stream(tooltip).map(line -> EnumChatFormatting.GRAY + line).toList();
    }

    public String getText() {
        return text;
    }

    public List<String> getTooltip() {
        return tooltip;
    }

    public Badge setColor(int color) {
        badgeTextColor = color;
        return this;
    }

    public int getColor() {
        return badgeTextColor;
    }

    public Badge setShadow(boolean shadow) {
        this.shadow = shadow;
        return this;
    }

    public boolean hasShadow() {
        return shadow;
    }

    public Badge setAlignment(NEIClientUtils.Alignment alignment) {
        this.alignment = alignment;
        return this;
    }

    public NEIClientUtils.Alignment getAlignment() {
        return alignment;
    }

    public void draw(Rectangle4i slot) {
        NEIClientUtils.drawNEIOverlayText(getText(), slot, 0.5F, getColor(), hasShadow(), getAlignment());
    }

    public static Badge notConsumed() {
        return new Badge(NEIClientUtils.translate("recipe.badge.nc"), NEIClientUtils.translate("recipe.badge.nc.tooltip"));
    }

    public static Badge notConsumedParallel() {
        return new Badge(NEIClientUtils.translate("recipe.badge.ncp"), NEIClientUtils.translate("recipe.badge.ncp.tooltip"));
    }

    public static Badge consumeChance(float chance) {
        String text = NEIClientUtils.formatChance(chance);
        return new Badge(text, NEIClientUtils.translate("recipe.badge.chance.consume", text));
    }

    public static Badge outputChance(float chance) {
        String text = NEIClientUtils.formatChance(chance);
        return new Badge(text, NEIClientUtils.translate("recipe.badge.chance.output", text));
    }
}
