package org.kylepitcock.legacyconnector.v1_18_2.world.structure;

import legacyconnector.v1_20_1.net.minecraftforge.registries.ForgeRegistryWrapper;
import legacyconnector.v1_20_1.net.minecraftforge.registries.IForgeRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;

/** Calls of a 1.18.2 jar on structure classes whose shape changed with the 1.19 structure rework (forward stage B, {@code mc-calls.tsv}). */
public final class Structures1182 {
    private Structures1182() {}

    private static volatile IForgeRegistry<?> structureFeatures;

    /**
     * Forge 1.18.2's {@code ForgeRegistries.STRUCTURE_FEATURES}: the structure type registry, where 1.18.2's structure features go, seen with those only
     * (vanilla's 1.21.1 types are no 1.18.2 structure feature: a mod listing the registry casts each entry; ATM7 run 71: Structures Compass's command).
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static IForgeRegistry structureFeatures() {
        IForgeRegistry<?> r = structureFeatures;
        if (r == null) {
            synchronized (Structures1182.class) {
                if (structureFeatures == null) {
                    structureFeatures = new ForgeRegistryWrapper(BuiltInRegistries.STRUCTURE_TYPE, v -> v instanceof StructureFeature1182);
                    // a faithfulness loss: 1.18.2 listed vanilla's structure features in this registry too (a mod listing it sees mod features only)
                    org.kylepitcock.legacyconnector.core.degraded.Degraded.note(org.kylepitcock.legacyconnector.core.degraded.Degraded.Category.OTHER,
                            "legacyconnector", "1.18.2 STRUCTURE_FEATURES without vanilla entries",
                            "Forge 1.18.2's STRUCTURE_FEATURES lists the 1.18.2 structure features of mods and the layer only; vanilla's structure types are not "
                                    + "1.18.2 features and are left out of it (a mod listing structures does not offer vanilla's)");
                }
                r = structureFeatures;
            }
        }
        return r;
    }

    /** Registers 1.18.2's vanilla jigsaw features as structure types of the layer (their structures are written as data with these type ids). */
    public static void install(net.neoforged.bus.api.IEventBus layerBus) {
        layerBus.addListener((net.neoforged.neoforge.registries.RegisterEvent e) -> e.register(net.minecraft.core.registries.Registries.STRUCTURE_TYPE, helper -> {
            helper.register(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("legacyconnector", "village_1182"), StructureFeature1182.VILLAGE);
            helper.register(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("legacyconnector", "pillager_outpost_1182"), StructureFeature1182.PILLAGER_OUTPOST);
            helper.register(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("legacyconnector", "bastion_remnant_1182"), StructureFeature1182.BASTION_REMNANT);
        }));
    }

    /** {@code new StructureStart(feature, chunk, references, pieces)}. */
    public static StructureStart newStart(ConfiguredStructureFeature1182<?> feature, ChunkPos chunk, int references, PiecesContainer pieces) {
        return new StructureStart(feature, chunk, references, pieces);
    }

    /** {@code StructureStart.getFeature()}: the 1.18.2 configured structure of the start, or null for a structure that is not one. */
    public static ConfiguredStructureFeature1182<?> getFeature(StructureStart start) {
        return start.getStructure() instanceof ConfiguredStructureFeature1182<?> c ? c : null;
    }
}
