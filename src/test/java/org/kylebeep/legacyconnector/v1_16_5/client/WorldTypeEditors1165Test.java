package org.kylebeep.legacyconnector.v1_16_5.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.mojang.serialization.Lifecycle;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_16_5.migrate.ForgeWorldType1165;
import org.kylebeep.legacyconnector.v1_16_5.world.WorldTypeGenerator1165;

/** What the "Customize" screen of a Forge 36 world type is handed: 1.16's creation screen held the generator the type itself had made. */
class WorldTypeEditors1165Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** The component's methods as a 1.16.5 mod calls them after the renames; the fields of the same names are static calls beside them. */
    @Test
    void theComponentHasThePublicMethodsOf116() throws Exception {
        Class<?> c = WorldGenSettingsComponent1165.class;
        for (var m : List.of(c.getMethod("registryHolder"), c.getMethod("updateSettings", net.minecraft.world.level.levelgen.WorldGenSettings.class),
                c.getMethod("isDebug"), c.getMethod("makeSettings", boolean.class))) {
            assertEquals(false, java.lang.reflect.Modifier.isStatic(m.getModifiers()), m.toString());
        }
        assertSame(RegistryAccess.class, c.getMethod("registryHolder").getReturnType());
        assertSame(net.minecraft.world.level.levelgen.WorldGenSettings.class, c.getMethod("makeSettings", boolean.class).getReturnType());
    }

    @Test
    void theScreenSeesTheTypesOwnGeneratorMadeWithTheSeed() {
        var vanilla = net.minecraft.data.registries.VanillaRegistries.createLookup();
        RegistryAccess registries = new RegistryAccess.ImmutableRegistryAccess(List.of(new MappedRegistry<>(Registries.BIOME, Lifecycle.stable()),
                new MappedRegistry<>(Registries.NOISE_SETTINGS, Lifecycle.stable()), new MappedRegistry<>(Registries.DIMENSION_TYPE, Lifecycle.stable())));
        ChunkGenerator own = new FlatLevelSource(new FlatLevelGeneratorSettings(java.util.Optional.empty(),
                vanilla.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS), List.of()));
        long[] seen = {0, 0};
        ForgeWorldType1165.IBasicChunkGeneratorFactory factory = (biomes, settings, seed) -> {
            seen[0]++;
            seen[1] = seed;
            assertSame(registries.registryOrThrow(Registries.BIOME), biomes);
            return own;
        };
        ForgeWorldType1165 type = new ForgeWorldType1165(factory);
        Holder<net.minecraft.world.level.dimension.DimensionType> overworld = vanilla.lookupOrThrow(Registries.DIMENSION_TYPE).getOrThrow(BuiltinDimensionTypes.OVERWORLD);
        WorldDimensions preset = new WorldDimensions(Map.of(LevelStem.OVERWORLD,
                new LevelStem(overworld, new WorldTypeGenerator1165(ResourceLocation.fromNamespaceAndPath("somemod", "islands"), true))));

        WorldDimensions handed = WorldTypeEditors1165.withGenerator(type, 42L, registries, preset);
        assertSame(own, handed.overworld());
        assertEquals(42L, seen[1]);

        // what a screen wrote back is the mod's already: opened again it starts with that
        assertSame(handed, WorldTypeEditors1165.withGenerator(type, 42L, registries, handed));
        assertEquals(1, seen[0]);
    }
}
