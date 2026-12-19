package org.kylepitcock.legacyconnector.compat.kubejs;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.kylepitcock.legacyconnector.core.scripts.ScriptRecipeJson;

/**
 * What one run of the translated scripts asked for: recipes to add (with their {@code legacyconnector:scripts/...} paths), recipes to
 * remove, item tag edits and furnace fuels. The KubeJS plugin applies them in the recipe, tag and data events; tests read them directly.
 * Also counts the calls by kind and lists what could not be resolved, for the log and the corpus report.
 */
public final class ZenChanges {
    /** A recipe a script added: where it came from and its JSON. */
    public record Recipe(String file, String path, JsonObject json) {}

    public final Map<String, Recipe> recipes = new LinkedHashMap<>();
    public ScriptRecipeJson.Removals removals = ScriptRecipeJson.Removals.empty();
    /** Item tag id to entries added ({@code mod:item} or {@code #tag}). */
    public final Map<String, Set<String>> tagAdds = new LinkedHashMap<>();
    public final Map<String, Set<String>> tagRemoves = new LinkedHashMap<>();
    /** Modern item id to burn time in ticks; 0 removes the item's fuel value. */
    public final Map<String, Integer> fuels = new LinkedHashMap<>();

    /** Calls by kind ({@code recipes.addShaped}, {@code oreDict.add}, {@code mods.x.Y.method}, ...). */
    public final Map<String, Integer> calls = new TreeMap<>();
    /** Members and calls nothing answered, by name ({@code mods.x.Y.method}, {@code IItemStack.someMember}). */
    public final Map<String, Integer> unresolved = new TreeMap<>();
    /** Statements the translator or the runtime could not express, as {@code file:line: text}. */
    public final List<String> unsupported = new ArrayList<>();
    /** Things a call did that the modern recipe cannot hold (recipe functions, NBT on results, ...), by kind. */
    public final Map<String, Integer> losses = new TreeMap<>();
    /** Script errors, as {@code file: message}. */
    public final List<String> errors = new ArrayList<>();
    /** Files run, files skipped (with the reason). */
    public final List<String> ran = new ArrayList<>();
    public final Map<String, String> skipped = new LinkedHashMap<>();

    void tagAdd(String tag, String entry) {
        tagAdds.computeIfAbsent(tag, k -> new LinkedHashSet<>()).add(entry);
    }

    void tagRemove(String tag, String entry) {
        tagRemoves.computeIfAbsent(tag, k -> new LinkedHashSet<>()).add(entry);
    }

    void count(String kind) {
        calls.merge(kind, 1, Integer::sum);
    }

    void unresolved(String what) {
        unresolved.merge(what, 1, Integer::sum);
    }

    void loss(String what) {
        losses.merge(what, 1, Integer::sum);
    }

    /** One line for the log. */
    public String summary() {
        ScriptRecipeJson.Removals r = removals;
        int removed = r.outputsCrafting().size() + r.outputsSmelting().size() + r.inputsSmelting().size() + r.ids().size()
                + r.modsCrafting().size() + (r.allCrafting() ? 1 : 0);
        int tags = tagAdds.values().stream().mapToInt(Set::size).sum() + tagRemoves.values().stream().mapToInt(Set::size).sum();
        return ran.size() + " file(s) run, " + skipped.size() + " skipped, " + recipes.size() + " recipe(s) added, " + removed
                + " removal(s), " + tags + " tag change(s), " + fuels.size() + " fuel(s), " + unresolved.size() + " unresolved member(s), "
                + unsupported.size() + " unsupported statement(s), " + errors.size() + " error(s)";
    }
}
