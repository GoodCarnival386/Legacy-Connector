package org.kylepitcock.legacyconnector.compat;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import org.kylepitcock.legacyconnector.compat.forestry.ApiaristArmor;
import org.kylepitcock.legacyconnector.compat.forestry.Backpacks;
import org.kylepitcock.legacyconnector.compat.forestry.ForestryBridge;
import org.kylepitcock.legacyconnector.compat.forestry.ForestryRecipes;
import org.kylepitcock.legacyconnector.compat.forestry.genetics.SpeciesData;
import org.kylepitcock.legacyconnector.core.pack.GeneratedPack;

/**
 * Wiring of the library bridges that live under compat/ (a legacy library's API on its modern replacement): their generated pack parts,
 * capabilities and client hooks. Called once from the mod constructor; each bridge checks itself whether it runs.
 */
public final class LibraryCompat {
    private LibraryCompat() {}

    public static void init(IEventBus modBus) {
        // The Forestry classes below link against modern Forestry's API: load them only when Forestry is installed (ModList is ready
        // at mod construction), or the layer itself fails to construct in every pack without Forestry.
        if (ForestryBridge.active()) Forestry.init(modBus);
    }

    /** Forestry 4.x API on Forestry CE: species, genera, lang, fuels and backpack models; mutations and machine recipes in the recipe pack. */
    private static final class Forestry {
        static void init(IEventBus modBus) {
            GeneratedPack.addContributor(SpeciesData.DATA);
            GeneratedPack.addContributor(ForestryRecipes.FUEL_DATA);
            GeneratedPack.addContributor(Backpacks.ASSETS);
            GeneratedPack.addRecipeContributor(SpeciesData.MUTATIONS);
            GeneratedPack.addRecipeContributor(ForestryRecipes.RECIPE_DATA);
            modBus.addListener(net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent.class, e -> {
                if (ForestryBridge.active()) ApiaristArmor.registerCapabilities(e);
            });
            if (FMLEnvironment.dist.isClient()) Client.init(modBus);
        }
    }

    private static final class Client {
        static void init(IEventBus modBus) {
            modBus.addListener(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item.class, Backpacks::registerItemColors);
        }
    }
}
