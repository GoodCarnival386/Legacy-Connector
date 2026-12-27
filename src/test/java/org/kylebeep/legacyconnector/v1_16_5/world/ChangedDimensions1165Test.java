package org.kylebeep.legacyconnector.v1_16_5.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.mojang.serialization.Lifecycle;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_16_5.migrate.Misc1165;

/** The Done button of a 1.16 world type's settings screen: the generator with the changed settings takes the place of the overworld's. */
class ChangedDimensions1165Test {
    private static HolderLookup.Provider vanilla;

    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        vanilla = net.minecraft.data.registries.VanillaRegistries.createLookup();
    }

    private static LevelStem stem() {
        var type = vanilla.lookupOrThrow(Registries.DIMENSION_TYPE).getOrThrow(BuiltinDimensionTypes.OVERWORLD);
        var plains = vanilla.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
        return new LevelStem(type, new FlatLevelSource(new FlatLevelGeneratorSettings(Optional.empty(), plains, List.of())));
    }

    @Test
    void theChangedOverworldTakesThePlaceOfTheOldOne() {
        LevelStem old = stem();
        LevelStem changed = stem();
        WorldGenSettings before = new WorldGenSettings(new WorldOptions(7L, true, false), new WorldDimensions(Map.of(LevelStem.OVERWORLD, old)));

        MappedRegistry<LevelStem> dimensions = Generators1165.dimensions(before);
        Object answer = Misc1165.registerOrOverrideValue(dimensions, OptionalInt.empty(), LevelStem.OVERWORLD, changed, Lifecycle.stable());
        WorldGenSettings after = Generators1165.worldGenSettings(7L, true, false, dimensions);

        assertSame(changed, answer);
        assertSame(changed.generator(), after.dimensions().overworld());
        assertEquals(1, dimensions.size());
        assertEquals(LevelStem.OVERWORLD, dimensions.getResourceKey(changed).orElseThrow());
        assertEquals(0, dimensions.getId(changed));
        assertEquals(-1, dimensions.getId(old));
    }

    @Test
    void whatAModChangesInTheDimensionsOfItsSettingsAfterwardsCounts() {
        MappedRegistry<LevelStem> dimensions = new MappedRegistry<>(Registries.LEVEL_STEM, Lifecycle.stable());
        Misc1165.registerValue(dimensions, LevelStem.OVERWORLD, stem(), Lifecycle.stable());
        Misc1165.registerValue(dimensions, LevelStem.NETHER, stem(), Lifecycle.stable());
        WorldGenSettings settings = Generators1165.worldGenSettings(7L, true, false, dimensions);

        LevelStem nether = stem();
        LevelStem end = stem();
        Misc1165.registerOrOverrideValue(Generators1165.dimensions(settings), OptionalInt.empty(), LevelStem.NETHER, nether, Lifecycle.stable());
        Misc1165.registerValue(Generators1165.dimensions(settings), LevelStem.END, end, Lifecycle.stable());

        assertSame(nether, settings.dimensions().dimensions().get(LevelStem.NETHER));
        assertSame(end, settings.dimensions().dimensions().get(LevelStem.END));
        assertEquals(3, settings.dimensions().dimensions().size());
    }
}
