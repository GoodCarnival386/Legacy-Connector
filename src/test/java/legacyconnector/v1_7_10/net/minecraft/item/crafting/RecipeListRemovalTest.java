package legacyconnector.v1_7_10.net.minecraft.item.crafting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Removing a vanilla entry from CraftingManager's list must shrink the list for every remover pattern. TConstruct 1.6.4 removes shaped recipes by
 * index and steps back ({@code list.remove(i--)}); when the vanilla entry stayed, the loop met it again forever and preInit never finished.
 */
class RecipeListRemovalTest {
    /** A vanilla view: any IRecipe object (the list never looks inside one). */
    private static IRecipe recipe(String name) {
        return (IRecipe) Proxy.newProxyInstance(IRecipe.class.getClassLoader(), new Class<?>[] {IRecipe.class}, (proxy, m, args) -> switch (m.getName()) {
            case "toString" -> name;
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> proxy == args[0];
            default -> null;
        });
    }

    /** A list with {@code vanilla} views first and {@code mods} mod entries (plain objects, so nothing is bridged). */
    @SuppressWarnings("unchecked")
    private static List<Object> list(List<IRecipe> vanilla, String... mods) throws Exception {
        return lists(vanilla, mods).get(0);
    }

    /** The list, and the mods' own list behind it. */
    @SuppressWarnings("unchecked")
    private static List<List<Object>> lists(List<IRecipe> vanilla, String... mods) throws Exception {
        Class<?> recipeList = null;
        Class<?> withVanilla = null;
        for (Class<?> c : CraftingManager.class.getDeclaredClasses()) {
            if (c.getSimpleName().equals("RecipeList")) recipeList = c;
            if (c.getSimpleName().equals("WithVanilla")) withVanilla = c;
        }
        Constructor<?> rc = recipeList.getDeclaredConstructor();
        rc.setAccessible(true);
        Object backing = rc.newInstance();
        Method untracked = recipeList.getDeclaredMethod("addUntracked", Object.class);
        untracked.setAccessible(true);
        for (String m : mods) untracked.invoke(backing, m);
        Constructor<?> wc = withVanilla.getDeclaredConstructor(recipeList);
        wc.setAccessible(true);
        List<Object> list = (List<Object>) wc.newInstance(backing);
        sync(list, vanilla);
        return List.of(list, (List<Object>) backing);
    }

    private static void sync(List<Object> list, List<IRecipe> vanilla) throws Exception {
        Method sync = list.getClass().getDeclaredMethod("sync", List.class);
        sync.setAccessible(true);
        sync.invoke(list, vanilla);
    }

    private static boolean doomed(Object o) {
        return o.toString().startsWith("pick");
    }

    @Test
    void anIndexLoopThatStepsBackFinishesAndRemovesEveryMatch() throws Exception {
        List<IRecipe> vanilla = List.of(recipe("pickaxe"), recipe("stick"), recipe("pickaxe2"));
        List<Object> list = list(vanilla, "pick-mod", "sword");
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            for (int i = 0; i < list.size(); i++) {
                if (doomed(list.get(i))) list.remove(i--);
            }
        });
        assertEquals(List.of("stick", "sword"), list.stream().map(Object::toString).toList());
        sync(list, vanilla);
        assertEquals(2, list.size(), "a later refresh does not bring the removed vanilla views back");
    }

    /** A mod remembers a recipe by its index; the vanilla part grows when a world's data packs load, and shrinks with some of them. */
    @Test
    void modRecipesKeepTheirPositionsWhenTheVanillaPartChanges() throws Exception {
        List<IRecipe> loading = List.of(recipe("a"), recipe("b"));
        List<Object> list = list(loading, "wand", "tools");
        list.add("table");
        assertEquals(4, list.size() - 1, "the index a mod stores right after adding");

        sync(list, List.of(recipe("a"), recipe("b"), recipe("c"), recipe("d")));
        assertEquals(List.of("a", "b", "wand", "tools", "table", "c", "d"), list.stream().map(Object::toString).toList());
        list.add("late");
        assertEquals("late", list.get(list.size() - 1), "added while a world runs: still the last one");
        list.remove(6);
        assertEquals(List.of("a", "b", "wand", "tools", "table", "c", "late"), list.stream().map(Object::toString).toList());

        sync(list, List.of(recipe("a")));
        assertEquals("wand", list.get(2));
        assertEquals("table", list.get(4));
        assertEquals("late", list.get(6), "the recipe that is gone leaves its place");
        list.remove(6);
        sync(list, List.of(recipe("a"), recipe("b")));
        assertEquals(List.of("a", "b", "wand", "tools", "table"), list.stream().map(Object::toString).toList());
    }

    /** The old game had one list: every way to read a kept one shows what was registered since. */
    @Test
    void aKeptListShowsWhatWasRegisteredAnotherWay() throws Exception {
        List<List<Object>> both = lists(List.of(recipe("a")), "wand");
        List<Object> kept = both.get(0), registered = both.get(1);
        registered.add("ore1");
        assertEquals(3, kept.size());
        registered.add("ore2");
        assertEquals("ore2", kept.get(3));
        registered.add("ore3");
        assertTrue(kept.contains("ore3"));
        registered.add("ore4");
        assertEquals(6, kept.toArray().length);
        registered.add("ore5");
        assertEquals(7, kept.stream().count());
        registered.add("ore6");
        List<Object> walked = new ArrayList<>();
        for (Object o : kept) walked.add(o);
        assertEquals(8, walked.size());
        registered.add("ore7");
        var back = kept.listIterator(kept.size());
        assertEquals("ore7", back.previous());

        // an index loop that registers while it runs meets the new ones, a walk fails as it did in the old game
        int seen = 0;
        for (int i = 0; i < kept.size(); i++, seen++) if (kept.get(i).equals("ore7")) registered.add("ore8");
        assertEquals(10, seen);
        org.junit.jupiter.api.Assertions.assertThrows(java.util.ConcurrentModificationException.class, () -> {
            for (Object o : kept) registered.add("again");
        });
    }

    /** Each way ArrayList has to remove, on the list with vanilla's views in front, against a plain ArrayList; a recipe was registered another way just before. */
    @Test
    void everyWayToRemoveWorksAsOnAnArrayList() throws Exception {
        for (var way : org.kylebeep.legacyconnector.core.ListRemovals.<Object>ways(o -> o.toString().startsWith("pick"), "table").entrySet()) {
            List<List<Object>> both = lists(List.of(recipe("pickaxe"), recipe("stick"), recipe("pickaxe2")), "pick-mod", "sword");
            List<Object> list = both.get(0);
            both.get(1).add("pick-late");
            both.get(1).add("late");
            List<Object> plain = new ArrayList<>(List.of("pickaxe", "stick", "pickaxe2", "pick-mod", "sword", "pick-late", "late"));
            way.getValue().accept(list);
            way.getValue().accept(plain);
            assertEquals(plain, list.stream().map(Object::toString).toList(), way.getKey());
            assertEquals(list.stream().filter(o -> o instanceof String).toList(), both.get(1), way.getKey() + ": the mods' own list");
        }
    }

    @Test
    void sortingKeepsBothListsInStep() throws Exception {
        List<List<Object>> both = lists(List.of(recipe("m")), "z", "b");
        List<Object> list = both.get(0);
        list.sort(java.util.Comparator.comparing(Object::toString));
        assertEquals(List.of("b", "z"), both.get(1));
        list.remove("z");
        assertEquals(List.of("b"), both.get(1));
        both.get(1).add("c");
        assertEquals(List.of("b", "m", "c"), list.stream().map(Object::toString).toList());
    }

    /** Applied Energistics of 1.6.4 keeps the list, registers recipes through GameRegistry in between and goes on adding to the kept list. */
    @Test
    void aKeptListTakesChangesAfterRecipesWereRegisteredAnotherWay() throws Exception {
        List<List<Object>> both = lists(List.of(recipe("a"), recipe("b")), "wand");
        List<Object> kept = both.get(0), registered = both.get(1);
        registered.add("ore1");
        registered.add("ore2");
        kept.add("cell");
        assertEquals(List.of("a", "b", "wand", "ore1", "ore2", "cell"), kept.stream().map(Object::toString).toList());

        registered.add("ore3");
        kept.add(3, "placed");
        assertEquals(List.of("a", "b", "wand", "placed", "ore1", "ore2", "cell", "ore3"), kept.stream().map(Object::toString).toList());

        registered.add(0, "first");
        assertEquals("wand", kept.remove(2));
        registered.add("last");
        assertEquals("placed", kept.set(3, "table"));
        assertEquals(List.of("first", "table", "ore1", "ore2", "cell", "ore3", "last"), registered);
        assertEquals(List.of("a", "b", "first", "table", "ore1", "ore2", "cell", "ore3", "last"), kept.stream().map(Object::toString).toList());
    }

    @Test
    void iteratorRemoveIfAndRemoveObjectAlsoRemoveVanillaEntries() throws Exception {
        IRecipe pick = recipe("pickaxe");
        List<IRecipe> vanilla = List.of(pick, recipe("stick"), recipe("pickaxe2"));
        List<Object> a = list(vanilla, "pick-mod", "sword");
        for (Iterator<Object> it = a.iterator(); it.hasNext();) if (doomed(it.next())) it.remove();
        assertEquals(List.of("stick", "sword"), a.stream().map(Object::toString).toList());

        List<Object> b = list(new ArrayList<>(vanilla), "pick-mod", "sword");
        assertTrue(b.removeIf(RecipeListRemovalTest::doomed));
        assertEquals(List.of("stick", "sword"), b.stream().map(Object::toString).toList());

        List<Object> c = list(new ArrayList<>(vanilla), "sword");
        assertTrue(c.remove(pick));
        assertFalse(c.contains(pick));
        assertEquals(3, c.size());
    }
}
