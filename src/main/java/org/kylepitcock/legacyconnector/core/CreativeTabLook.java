package org.kylepitcock.legacyconnector.core;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;

/**
 * The look a mod gave its creative tab (up to 1.12.2): the panel's image {@code textures/gui/container/creative_inventory/tab_<name>}, whether the
 * title and the scroll bar are drawn, and the title's colour. The modern screen draws the same 195x136 image from the same place.
 */
public final class CreativeTabLook {
    private static final String FOLDER = "textures/gui/container/creative_inventory/tab_";
    /** The panel every tab has when it names none. */
    private static final String DEFAULT = "items.png";

    private CreativeTabLook() {}

    /** What the tab says; each answer is the mod's code. */
    public interface Look {
        /** The image's namespace and path. */
        String background();

        boolean title();

        boolean scrollBar();

        int titleColor();
    }

    /** The background to set for a tab's image ("namespace:path" or a path), or null for the default panel. */
    static ResourceLocation background(String image) {
        if (image == null) return null;
        int colon = image.indexOf(':');
        String ns = colon < 0 ? "minecraft" : Ids.namespace(image.substring(0, colon));
        String path = Ids.normalizePath(image.substring(colon + 1));
        if (ns.equals("minecraft") && (path.equals(FOLDER + DEFAULT) || path.equals(FOLDER))) return null;
        return ResourceLocation.tryBuild(ns, path);
    }

    /** The image of a background name ({@code setBackgroundImageName("mymod.png")}). */
    public static String image(String name) {
        return FOLDER + (name == null ? DEFAULT : name);
    }

    /** Gives the tab its look; a tab whose code throws keeps the normal one. Called after {@code withSearchBar}, which sets a background of its own. */
    public static void apply(CreativeModeTab.Builder builder, String label, Look look) {
        try {
            ResourceLocation background = background(look.background());
            if (background != null) builder.backgroundTexture(background);
            if (!look.title()) builder.hideTitle();
            if (!look.scrollBar()) builder.noScrollBar();
            builder.withLabelColor(look.titleColor());
        } catch (RuntimeException | LinkageError e) {
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/Tabs").warn("Could not ask creative tab {} for its look", label, e);
        }
    }
}
