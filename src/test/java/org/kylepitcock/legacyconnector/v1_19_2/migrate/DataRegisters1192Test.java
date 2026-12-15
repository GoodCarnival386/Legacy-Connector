package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * A 1.19.2 mod's deferred register on a built-in world generation registry, read back by key through {@code BuiltinRegistries} before anything asked
 * its holder (a mod reads its own placed feature while it builds a biome at the biome event): Forge filled the register at its registry's event, so the
 * entry is there.
 */
class DataRegisters1192Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void aPendingDeferredEntryIsMadeWhenTheStandInIsAskedForItsKey() {
        DeferredRegister<PlacedFeature> register = DeferredRegister.create(Registries.PLACED_FEATURE, "dr1192test");
        int[] calls = {0};
        PlacedFeature feature = new PlacedFeature(Holder.direct(new ConfiguredFeature<>(Feature.NO_OP, NoneFeatureConfiguration.INSTANCE)), List.of());
        DataRegisters1192.register(register, "placed_disk", () -> {
            calls[0]++;
            return feature;
        });
        assertEquals(0, calls[0], "the entry waits for its first read");
        Registry<PlacedFeature> standIn = (Registry<PlacedFeature>) BuiltinRegistries1192.registry("PLACED_FEATURE");
        ResourceKey<PlacedFeature> key = ResourceKey.create(Registries.PLACED_FEATURE, ResourceLocation.fromNamespaceAndPath("dr1192test", "placed_disk"));
        Holder.Reference<PlacedFeature> holder = standIn.getHolderOrThrow(key);
        assertSame(feature, holder.value());
        assertTrue(standIn.containsKey(ResourceLocation.fromNamespaceAndPath("dr1192test", "placed_disk")));
        assertEquals(1, calls[0]);
        DataRegisters1192.flush();
        assertEquals(1, calls[0], "made once");
    }

    /** A supplier that reads its own entry by key through the stand-in (directly or through another lookup) does not recurse. */
    @Test
    @SuppressWarnings({"unchecked"})
    void aSupplierReadingItsOwnKeyDoesNotRecurse() {
        DeferredRegister<PlacedFeature> register = DeferredRegister.create(Registries.PLACED_FEATURE, "dr1192test");
        Registry<PlacedFeature> standIn = (Registry<PlacedFeature>) BuiltinRegistries1192.registry("PLACED_FEATURE");
        ResourceKey<PlacedFeature> key = ResourceKey.create(Registries.PLACED_FEATURE, ResourceLocation.fromNamespaceAndPath("dr1192test", "self"));
        PlacedFeature feature = new PlacedFeature(Holder.direct(new ConfiguredFeature<>(Feature.NO_OP, NoneFeatureConfiguration.INSTANCE)), List.of());
        boolean[] sawItself = {true};
        DataRegisters1192.register(register, "self", () -> {
            sawItself[0] = standIn.containsKey(key);
            return feature;
        });
        assertSame(feature, standIn.getHolderOrThrow(key).value());
        assertEquals(false, sawItself[0]);
    }
}
