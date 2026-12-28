package org.kylebeep.legacyconnector.v1_16_5.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import org.kylebeep.legacyconnector.core.client.WorldTypeEditors;
import org.kylebeep.legacyconnector.v1_16_5.migrate.ForgeWorldType1165;
import org.kylebeep.legacyconnector.v1_16_5.world.Registries1165;
import org.kylebeep.legacyconnector.v1_16_5.world.WorldTypeGenerator1165;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The "Customize" screens of Forge 36 world types. A screen made here writes its choice into the creation screen's world settings
 * ({@code WorldGenSettingsComponent1165}), as in 1.16.
 */
public final class WorldTypeEditors1165 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/1.16.5");
    private static boolean installed;

    private WorldTypeEditors1165() {}

    public static synchronized void install() {
        if (installed) return;
        installed = true;
        WorldTypeEditors.add(WorldTypeEditors1165::types, null);
    }

    private static Map<ResourceLocation, WorldTypeEditors.Type> types() {
        Map<ResourceLocation, WorldTypeEditors.Type> out = new HashMap<>();
        for (ForgeWorldType1165 type : ForgeWorldType1165.all()) {
            ResourceLocation id = Registries1165.worldTypeId(type);
            if (id == null || !(ForgeWorldType1165.editor(type) instanceof PresetEditor1165 editor)) continue;
            out.put(id, new WorldTypeEditors.Type(null,
                    (screen, context) -> open(type, editor, screen, context), null));
        }
        return out;
    }

    private static Screen open(ForgeWorldType1165 type, PresetEditor1165 editor, CreateWorldScreen from, WorldCreationContext context) {
        try {
            return editor.createEditScreen(from, new WorldGenSettings(context.options(), withGenerator(type, context.options().seed(),
                    context.worldgenLoadContext(), context.selectedDimensions())));
        } catch (RuntimeException | LinkageError e) {
            LOG.warn("The settings screen of world type {} failed to open", Registries1165.worldTypeId(type), e);
            return from;
        }
    }

    /**
     * The world settings as 1.16's creation screen held them: with the generator the type itself makes ({@code ForgeWorldType.createChunkGenerator}), where
     * the preset has the layer's stand-in that makes it when the world starts. A mod's screen reads its settings from its own generator.
     */
    static WorldDimensions withGenerator(ForgeWorldType1165 type, long seed, RegistryAccess registries, WorldDimensions dimensions) {
        if (!(dimensions.overworld() instanceof WorldTypeGenerator1165)) return dimensions;
        ChunkGenerator own = type.createChunkGenerator(registries.registryOrThrow(Registries.BIOME), registries.registryOrThrow(Registries.NOISE_SETTINGS), seed, "");
        return own == null ? dimensions : dimensions.replaceOverworldGenerator(registries, own);
    }
}
