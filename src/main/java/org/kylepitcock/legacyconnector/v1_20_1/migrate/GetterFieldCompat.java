package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * Reads of the fields that NeoForge 1.21.1 turns into getters (its ReplaceFieldWithGetterAccess coremod). A 1.20.1 mod opened them with an access transformer
 * and read them directly; those fields must stay private now, so the read becomes the getter, which also returns the value with biome and structure
 * modifiers applied (mc-calls.tsv {@code $get$} rows; the loader drops the access transformer lines).
 */
public final class GetterFieldCompat {
    private GetterFieldCompat() {}

    public static Biome.ClimateSettings climateSettings(Biome biome) {
        return biome.getModifiedClimateSettings();
    }

    public static BiomeSpecialEffects specialEffects(Biome biome) {
        return biome.getModifiedSpecialEffects();
    }

    public static Structure.StructureSettings structureSettings(Structure structure) {
        return structure.getModifiedStructureSettings();
    }

    public static Block potted(FlowerPotBlock pot) {
        return pot.getPotted();
    }
}
