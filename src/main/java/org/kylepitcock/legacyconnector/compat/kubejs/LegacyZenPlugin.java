package org.kylepitcock.legacyconnector.compat.kubejs;

import dev.latvian.mods.kubejs.event.EventResult;
import dev.latvian.mods.kubejs.generator.KubeDataGenerator;
import dev.latvian.mods.kubejs.plugin.ClassFilter;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.plugin.builtin.event.ServerEvents;
import dev.latvian.mods.kubejs.recipe.KubeRecipe;
import dev.latvian.mods.kubejs.recipe.RecipesKubeEvent;
import dev.latvian.mods.kubejs.script.BindingRegistry;
import dev.latvian.mods.kubejs.script.ScriptManager;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.latvian.mods.kubejs.script.SourceLine;
import dev.latvian.mods.kubejs.script.data.GeneratedDataStage;
import dev.latvian.mods.kubejs.server.tag.TagKubeEvent;
import dev.latvian.mods.kubejs.util.KubeResourceLocation;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.registries.datamaps.builtin.FurnaceFuel;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;
import org.kylepitcock.legacyconnector.core.scripts.LegacyScripts;
import org.kylepitcock.legacyconnector.core.scripts.ScriptRecipeJson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Legacy ZenScript on KubeJS (registered in {@code kubejs.plugins.txt}, so only KubeJS ever loads this class). On each server script load
 * the MineTweaker 3 / CraftTweaker 4 files of {@code legacy-scripts/1.7.10} and {@code legacy-scripts/1.12.2} are translated
 * ({@code zen/ZenTranslator}) into {@code .legacyconnector/kubejs/<version>/} and loaded as server scripts with the {@code LegacyZen}
 * binding; after loading they run in CraftTweaker's order ({@link LegacyZen#runAll}). Their recipe changes go through KubeJS's recipe
 * event, ore dictionary edits through its item tag event and furnace fuels through its data map generator. Switch:
 * {@code scripts.kubejs} (on); off, or without KubeJS, the data path ({@code core/scripts/LegacyScripts}) reads the files as before.
 */
public final class LegacyZenPlugin implements KubeJSPlugin {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/ZenScript");
    private static final String NS = "legacyconnector";

    /** The runtime of the current server script load. */
    private static volatile LegacyZen current;
    private static volatile ZenChanges changes = new ZenChanges();

    private static boolean enabled() {
        return LegacyScripts.kubeJsRunsZenScript();
    }

    @Override
    public void registerClasses(ClassFilter filter) {
        filter.allow("org.kylepitcock.legacyconnector.compat.kubejs");
    }

    @Override
    public void beforeScriptsLoaded(ScriptManager manager) {
        if (manager.scriptType != ScriptType.SERVER || !enabled()) return;
        current = new LegacyZen(new GameZenHost());
        Path game = FMLPaths.GAMEDIR.get();
        Path out = game.resolve(".legacyconnector").resolve("kubejs");
        List<String> versions = new ArrayList<>(List.of("1.7.10"));
        if (!LegacyScripts.originalCraftTweaker4Runs()) versions.add("1.12.2");
        try {
            var report = ZenScriptFiles.translate(game.resolve("legacy-scripts"), out, versions);
            if (report.files() == 0) return;
            LOG.info("Legacy ZenScript: {} file(s), {} translated now ({} diagnostic(s)), loaded as KubeJS server scripts from {}",
                    report.files(), report.translated(), report.diagnostics(), game.relativize(out));
            manager.loadPackFromDirectory(out, NS, false);
        } catch (Exception e) {
            LOG.error("Legacy ZenScript could not be translated for KubeJS", e);
        }
    }

    @Override
    public void registerBindings(BindingRegistry bindings) {
        if (bindings.type() == ScriptType.SERVER && current != null) bindings.add("LegacyZen", current);
    }

    @Override
    public void afterScriptsLoaded(ScriptManager manager) {
        if (manager.scriptType != ScriptType.SERVER || current == null) return;
        LegacyZen zen = current;
        ZenChanges result = zen.registered() == 0 ? new ZenChanges() : zen.runAll(manager.contextFactory.enter());
        changes = result;
        if (zen.registered() > 0) {
            LOG.info("Legacy ZenScript run: {}", result.summary());
            if (!result.unresolved.isEmpty()) LOG.info("Legacy ZenScript members not available: {}", result.unresolved);
            if (!result.losses.isEmpty()) LOG.info("Legacy ZenScript parts a modern recipe cannot hold: {}", result.losses);
            result.skipped.forEach((file, why) -> LOG.info("Legacy ZenScript {} skipped: {}", file, why));
        }
        ServerEvents.RECIPES.listenJava(ScriptType.SERVER, null, event -> {
            applyRecipes((RecipesKubeEvent) event, changes);
            return EventResult.PASS;
        });
        ServerEvents.TAGS.listenJava(ScriptType.SERVER, Registries.ITEM, event -> {
            applyTags((TagKubeEvent) event, changes);
            return EventResult.PASS;
        });
        ServerEvents.GENERATE_DATA.listenJava(ScriptType.SERVER, GeneratedDataStage.LAST, event -> {
            applyFuels((KubeDataGenerator) event, changes);
            return EventResult.PASS;
        });
    }

    private static void applyRecipes(RecipesKubeEvent event, ZenChanges c) {
        ScriptRecipeJson.Removals removals = c.removals;
        int removed = 0;
        if (!removals.isEmpty()) {
            for (KubeRecipe recipe : event.originalRecipes.values()) {
                if (recipe.removed || recipe.id == null) continue;
                var json = recipe.json != null ? recipe.json : recipe.originalJson;
                if (ScriptRecipeJson.removes(removals, recipe.id, json)) {
                    recipe.remove();
                    removed++;
                }
            }
        }
        int added = 0;
        for (ZenChanges.Recipe r : c.recipes.values()) {
            var result = event.parseJson(r.json().deepCopy(), SourceLine.of("legacy-scripts/" + r.file(), 0));
            if (result.result().isPresent()) {
                result.result().get().id(new KubeResourceLocation(ResourceLocation.fromNamespaceAndPath(NS, "scripts/" + r.path())));
                added++;
            } else {
                LOG.warn("legacy-scripts/{}: recipe {} not added: {}", r.file(), r.path(),
                        result.error().map(Object::toString).orElse("unknown error"));
            }
        }
        if (added + removed > 0) LOG.info("Legacy ZenScript recipes: {} added, {} removed", added, removed);
    }

    private static void applyTags(TagKubeEvent event, ZenChanges c) {
        for (Map.Entry<String, Set<String>> e : c.tagAdds.entrySet()) {
            event.add(ResourceLocation.parse(e.getKey()), e.getValue().toArray());
        }
        for (Map.Entry<String, Set<String>> e : c.tagRemoves.entrySet()) {
            event.remove(ResourceLocation.parse(e.getKey()), e.getValue().toArray());
        }
    }

    private static void applyFuels(KubeDataGenerator generator, ZenChanges c) {
        if (c.fuels.isEmpty()) return;
        generator.dataMap(NeoForgeDataMaps.FURNACE_FUELS, file -> {
            for (Map.Entry<String, Integer> e : c.fuels.entrySet()) {
                var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(e.getKey()));
                if (item == Items.AIR) continue;
                if (e.getValue() <= 0) file.remove(item);
                else file.add(item, new FurnaceFuel(e.getValue()));
            }
        });
    }
}
