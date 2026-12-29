package org.kylebeep.legacyconnector.compat.emi;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** What EMI's API does not offer, asked from its classes by name. An EMI without one of those loses only that answer. */
final class EmiInside {
    private EmiInside() {}

    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/EMI1122");
    private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();
    private static final String ROOT = "dev.emi.emi.";

    private static <T> T failed(String what, Throwable e, T otherwise) {
        if (FAILED.add(what)) LOG.warn("EMI does not answer {}: {}", what, e.toString());
        return otherwise;
    }

    private static Method method(String cls, String name, Class<?>... types) throws ReflectiveOperationException {
        Method m = Class.forName(ROOT + cls).getDeclaredMethod(name, types);
        m.setAccessible(true);
        return m;
    }

    private static Object field(String cls, String name, Object of) throws ReflectiveOperationException {
        Field f = Class.forName(ROOT + cls).getDeclaredField(name);
        f.setAccessible(true);
        return f.get(of);
    }

    // ---------------------------------------------------------------- recipes

    /** A recipe on EMI's recipe screen and its frame there. */
    record Shown(EmiRecipe recipe, int x, int y, int width, int height) {}

    /** What the recipe screen shows now; nothing on another screen. */
    static List<Shown> shown(Object screen) {
        if (screen == null || !screen.getClass().getName().equals(ROOT + "screen.RecipeScreen")) return List.of();
        try {
            List<Shown> out = new ArrayList<>();
            for (Object group : (List<?>) field("screen.RecipeScreen", "currentPage", screen)) {
                Object recipe = field("screen.WidgetGroup", "recipe", group);
                if (recipe == null) continue;
                out.add(new Shown((EmiRecipe) recipe, (int) field("screen.WidgetGroup", "x", group), (int) field("screen.WidgetGroup", "y", group),
                        (int) field("screen.WidgetGroup", "width", group), (int) field("screen.WidgetGroup", "height", group)));
            }
            return out;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return failed("which recipes it shows", e, List.of());
        }
    }

    /** Opens the recipes of several categories; EMI's API opens one. */
    static boolean show(List<EmiRecipeCategory> categories) {
        Map<EmiRecipeCategory, List<EmiRecipe>> pages = new LinkedHashMap<>();
        for (var c : categories) {
            var recipes = EmiApi.getRecipeManager().getRecipes(c);
            if (!recipes.isEmpty()) pages.put(c, recipes);
        }
        if (pages.isEmpty()) return false;
        if (pages.size() > 1) {
            try {
                method("api.EmiApi", "setPages", Map.class, EmiIngredient.class).invoke(null, pages, EmiStack.EMPTY);
                return true;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                failed("a view of several categories", e, null);
            }
        }
        EmiApi.displayRecipeCategory(pages.keySet().iterator().next());
        return true;
    }

    /** EMI's own furnace page of a recipe. */
    static EmiRecipe cooking(Recipe<?> recipe) {
        try {
            return (EmiRecipe) Class.forName(ROOT + "recipe.EmiCookingRecipe").getConstructor(AbstractCookingRecipe.class, EmiRecipeCategory.class, int.class, boolean.class)
                    .newInstance(recipe, dev.emi.emi.api.recipe.VanillaEmiRecipeCategories.SMELTING, 1, false);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return failed("a furnace recipe", e, null);
        }
    }

    /** EMI's own brewing page of a recipe. */
    static EmiRecipe brewing(EmiStack potion, EmiIngredient ingredient, EmiStack made, ResourceLocation id) {
        try {
            return (EmiRecipe) Class.forName(ROOT + "recipe.EmiBrewingRecipe").getConstructor(EmiStack.class, EmiIngredient.class, EmiStack.class, ResourceLocation.class)
                    .newInstance(potion, ingredient, made, id);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return failed("a brewing recipe", e, null);
        }
    }

    // ---------------------------------------------------------------- reloading

    /** Loaded, and done with the second round over the recipes that EMI starts on a thread of its own: a reload would empty what that one reads. */
    static boolean loaded() {
        try {
            return (boolean) method("runtime.EmiReloadManager", "isLoaded").invoke(null) && field("registry.EmiRecipes", "activeWorker", null) == null;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return failed("whether it has loaded", e, false);
        }
    }

    static boolean reload() {
        try {
            method("runtime.EmiReloadManager", "reload").invoke(null);
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return failed("a reload (what a mod changed shows after the next world join)", e, false);
        }
    }

    // ---------------------------------------------------------------- its lists

    private static Object type(String name) throws ReflectiveOperationException {
        return field("config.SidebarType", name, null);
    }

    /** The kind of list a position lies in ({@code INDEX}, {@code FAVORITES}, ...), or null beside them. */
    static String listAt(int x, int y) {
        try {
            Object space = method("screen.EmiScreenManager", "getHoveredSpace", int.class, int.class).invoke(null, x, y);
            return space == null ? null : ((Enum<?>) method("screen.EmiScreenManager$ScreenSpace", "getType").invoke(space)).name();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return failed("which list is under the mouse", e, null);
        }
    }

    static boolean listVisible(String type) {
        try {
            return (boolean) method("screen.EmiScreenManager", "hasSidebarVisible", Class.forName(ROOT + "config.SidebarType")).invoke(null, type(type));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return failed("which lists it shows", e, false);
        }
    }

    /** What the search leaves of the list. */
    @SuppressWarnings("unchecked")
    static List<EmiIngredient> searched() {
        try {
            return List.copyOf((List<EmiIngredient>) field("search.EmiSearch", "stacks", null));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return failed("what its search found", e, List.of());
        }
    }

    /** What the list holds so far while plugins are registering: EMI takes a stack it has a second time. */
    @SuppressWarnings("unchecked")
    static List<EmiStack> known() {
        try {
            return List.copyOf((List<EmiStack>) field("registry.EmiStackList", "stacks", null));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return failed("what its list holds", e, List.of());
        }
    }

    /** The stacks that are not in the list yet. */
    static List<EmiStack> missing(List<EmiStack> stacks, List<EmiStack> known) {
        if (stacks.isEmpty()) return stacks;
        Map<Object, List<EmiStack>> byKey = new java.util.HashMap<>();
        for (EmiStack s : known) byKey.computeIfAbsent(s.getKey(), k -> new ArrayList<>()).add(s);
        return stacks.stream().filter(s -> byKey.getOrDefault(s.getKey(), List.of()).stream().noneMatch(o -> same(o, s))).toList();
    }

    static boolean same(EmiStack a, EmiStack b) {
        return a.getKey().equals(b.getKey()) && a.getComponentChanges().equals(b.getComponentChanges());
    }

    /** What the shown page of the list holds. */
    @SuppressWarnings("unchecked")
    static List<EmiIngredient> page() {
        List<EmiIngredient> out = new ArrayList<>();
        try {
            Object index = type("INDEX");
            for (Object panel : (List<Object>) field("screen.EmiScreenManager", "panels", null)) {
                if (!(boolean) method("screen.EmiScreenManager$SidebarPanel", "isVisible").invoke(panel)) continue;
                int page = (int) field("screen.EmiScreenManager$SidebarPanel", "page", panel);
                Object main = field("screen.EmiScreenManager$SidebarPanel", "space", panel);
                for (Object space : (List<Object>) method("screen.EmiScreenManager$SidebarPanel", "getSpaces").invoke(panel)) {
                    if (method("screen.EmiScreenManager$ScreenSpace", "getType").invoke(space) != index) continue;
                    out.addAll((List<EmiIngredient>) method("screen.EmiScreenManager$ScreenSpace", "getPage", int.class).invoke(space, space == main ? page : 0));
                }
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            failed("what its list shows", e, null);
        }
        return out;
    }

    static EditBox searchField() {
        try {
            return (EditBox) field("screen.EmiScreenManager", "search", null);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return failed("where its search field is", e, null);
        }
    }

    /** Adds a bookmark; false when it was one already. */
    static boolean favorite(EmiStack stack) {
        try {
            var all = (List<?>) field("runtime.EmiFavorites", "favorites", null);
            int before = all.size();
            method("runtime.EmiFavorites", "addFavorite", EmiIngredient.class).invoke(null, stack);
            return ((List<?>) field("runtime.EmiFavorites", "favorites", null)).size() > before;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return failed("a new bookmark", e, false);
        }
    }

    // ---------------------------------------------------------------- switches

    static boolean config(String name, boolean otherwise) {
        try {
            return (boolean) field("config.EmiConfig", name, null);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return failed("its setting " + name, e, otherwise);
        }
    }

    static void toggleVisible() {
        try {
            method("screen.EmiScreenManager", "toggleVisibility", boolean.class).invoke(null, false);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            failed("hiding its lists", e, null);
        }
    }
}
