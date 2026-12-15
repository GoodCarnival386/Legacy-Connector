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

    /** Forge 1.18.2's {@code ForgeRegistries.STRUCTURE_FEATURES}: the structure type registry, where 1.18.2's structure features go. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static IForgeRegistry structureFeatures() {
        IForgeRegistry<?> r = structureFeatures;
        if (r == null) {
            synchronized (Structures1182.class) {
                if (structureFeatures == null) structureFeatures = new ForgeRegistryWrapper(BuiltInRegistries.STRUCTURE_TYPE);
                r = structureFeatures;
            }
        }
        return r;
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
