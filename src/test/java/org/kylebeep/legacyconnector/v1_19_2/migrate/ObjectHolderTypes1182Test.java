package org.kylebeep.legacyconnector.v1_19_2.migrate;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_20_1.ObjectHolders1201;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A 1.18.2 object holder names no registry: its field type picks one, Forge 40's worldgen types included (Cyclops' foliage placer holder). */
class ObjectHolderTypes1182Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        Worldgen1192Test.bootstrap();
    }

    @Test
    void worldgenTypesFindTheirRegistry() {
        assertSame(BuiltInRegistries.FOLIAGE_PLACER_TYPE, ObjectHolders1201.registryForType(FoliagePlacerType.class));
        assertSame(BuiltInRegistries.TREE_DECORATOR_TYPE, ObjectHolders1201.registryForType(TreeDecoratorType.class));
        assertSame(BuiltInRegistries.BLOCK, ObjectHolders1201.registryForType(net.minecraft.world.level.block.Block.class));
        assertNull(ObjectHolders1201.registryForType(String.class));
    }

    /** The fields a mod's holder class has. */
    static class Holders {
        public static net.minecraft.world.level.biome.Biome marsh;
        public static org.kylebeep.legacyconnector.v1_16_5.migrate.SurfaceBuilder1165 builder;
    }

    @Test
    void aBiomeFieldAsksTheBiomesModsRegistered() throws Exception {
        Class<?> type = Holders.class.getField("marsh").getType();
        assertTrue(ObjectHolders1201.isBiome("", type));
        assertTrue(ObjectHolders1201.isBiome("minecraft:worldgen/biome", type));
        assertTrue(ObjectHolders1201.isBiome("worldgen/biome", Object.class));
        assertFalse(ObjectHolders1201.isBiome("", net.minecraft.world.level.block.Block.class));
        assertFalse(ObjectHolders1201.isBiome("minecraft:block", type));

        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("holdertest", "marsh");
        assertNull(ObjectHolders1201.biome(id), "nothing registered yet");
        Object marsh = BuiltinRegistries1192.vanillaValue(Registries.BIOME, ResourceLocation.withDefaultNamespace("swamp"));
        assertTrue(BuiltinRegistries1192.registerData(Registries.BIOME, id, marsh));
        assertSame(marsh, ObjectHolders1201.biome(id));
    }

    @Test
    void aSurfaceBuilderFieldFindsTheLayersRegistry() throws Exception {
        assertSame(org.kylebeep.legacyconnector.v1_16_5.world.SurfaceBuilders1165.own(),
                ObjectHolders1201.registryForType(Holders.class.getField("builder").getType()));
    }
}
