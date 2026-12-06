package org.kylepitcock.legacyconnector.compat;

import java.util.function.Supplier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import org.kylepitcock.legacyconnector.compat.forestry.ApiaristArmor;
import org.kylepitcock.legacyconnector.compat.forestry.Backpacks;
import org.kylepitcock.legacyconnector.compat.forestry.ForestryRecipes;
import org.kylepitcock.legacyconnector.compat.forestry.genetics.SpeciesData;
import org.kylepitcock.legacyconnector.core.LegacyConfig;
import org.kylepitcock.legacyconnector.core.pack.GeneratedPack;

/**
 * Wiring of the library bridges that live under compat/ (a legacy library's API on its modern replacement): their generated pack parts,
 * capabilities and client hooks. Called once from the mod constructor; each bridge checks itself whether it runs.
 *
 * <p>The Forestry bridge classes implement and use Forestry CE's API, so they must not even be loaded without Forestry CE: every
 * reference to them sits behind {@link #forestry()}, which itself touches no Forestry type (reading {@code Backpacks.ASSETS} in the
 * constructor initialized {@code Backpacks} and failed the whole layer with {@code NoClassDefFoundError: forestry/api/core/backpacks/...}).
 */
public final class LibraryCompat {
    private LibraryCompat() {}

    /** Forestry CE is loaded and the bridge enabled (same rule as {@code ForestryBridge.active()}, without loading that class). */
    static boolean forestry() {
        try {
            return LegacyConfig.bridgeEnabled("forestry") && ModList.get() != null && ModList.get().isLoaded("forestry");
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** A contributor that is resolved, and its class loaded, only when Forestry CE is there. */
    private static GeneratedPack.Contributor ifForestry(Supplier<GeneratedPack.Contributor> c) {
        return (type, out) -> {
            if (forestry()) c.get().contribute(type, out);
        };
    }

    public static void init(IEventBus modBus) {
        // Forestry 4.x API on Forestry CE: species, genera, lang, fuels and backpack models; mutations and machine recipes in the recipe pack
        GeneratedPack.addContributor(ifForestry(() -> SpeciesData.DATA));
        GeneratedPack.addContributor(ifForestry(() -> ForestryRecipes.FUEL_DATA));
        GeneratedPack.addContributor(ifForestry(() -> Backpacks.ASSETS));
        GeneratedPack.addRecipeContributor(ifForestry(() -> SpeciesData.MUTATIONS));
        GeneratedPack.addRecipeContributor(ifForestry(() -> ForestryRecipes.RECIPE_DATA));
        modBus.addListener(net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent.class, e -> {
            if (forestry()) ApiaristArmor.registerCapabilities(e);
        });
        if (FMLEnvironment.dist.isClient()) Client.init(modBus);
    }

    private static final class Client {
        static void init(IEventBus modBus) {
            modBus.addListener(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item.class, e -> {
                if (forestry()) Backpacks.registerItemColors(e);
            });
        }
    }
}
