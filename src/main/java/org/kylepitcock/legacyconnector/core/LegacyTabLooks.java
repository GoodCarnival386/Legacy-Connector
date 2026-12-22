package org.kylepitcock.legacyconnector.core;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.fml.ModList;

/**
 * How a legacy creative tab looks when it is open: its own background picture ({@code textures/gui/container/creative_inventory/tab_<name>}, the
 * same place and layout as today), whether its title is drawn and whether it scrolls. The modern builder has a setting for each.
 */
public final class LegacyTabLooks {
    private static final String FOLDER = "textures/gui/container/creative_inventory/";

    private LegacyTabLooks() {}

    /** @param background the picture the tab names; the game's plain one, or one that nobody ships, leaves the builder's own (a missing picture is not drawn). */
    public static void apply(CreativeModeTab.Builder builder, String namespace, String background, boolean title, boolean scrolls) {
        ResourceLocation picture = picture(namespace, background, LegacyTabLooks::shipped);
        if (picture != null) builder.backgroundTexture(picture);
        if (!title) builder.hideTitle();
        if (!scrolls) builder.noScrollBar();
    }

    /** The file name a tab gave ("furniture.png") as the picture's path. */
    public static String path(String name) {
        return FOLDER + "tab_" + name;
    }

    static ResourceLocation picture(String namespace, String path, java.util.function.Predicate<ResourceLocation> shipped) {
        if (path == null || path.equals(path("items.png"))) return null;
        ResourceLocation id = ResourceLocation.tryBuild(namespace == null ? "minecraft" : Ids.namespace(namespace), Ids.normalizePath(path));
        if (id == null) return null;
        boolean game = id.getNamespace().equals("minecraft") && (id.getPath().equals(path("item_search.png")) || id.getPath().equals(path("inventory.png")));
        return game || shipped.test(id) ? id : null;
    }

    /** Whether some mod file has the picture. Asked while mods load, before there is a resource manager. */
    private static boolean shipped(ResourceLocation id) {
        ModList mods = ModList.get();
        if (mods == null) return false;
        for (var info : mods.getModFiles()) {
            try {
                java.nio.file.Path file = info.getFile().findResource(("assets/" + id.getNamespace() + "/" + id.getPath()).split("/"));
                if (file != null && java.nio.file.Files.exists(file)) return true;
            } catch (RuntimeException e) {
                // a mod file without readable resources has no picture
            }
        }
        return false;
    }
}
