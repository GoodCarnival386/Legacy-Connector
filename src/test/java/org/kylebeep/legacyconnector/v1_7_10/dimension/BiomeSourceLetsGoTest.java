package org.kylebeep.legacyconnector.v1_7_10.dimension;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.lang.ref.WeakReference;
import net.minecraft.core.HolderSet;
import net.minecraft.server.level.ServerLevel;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;

/** The registries of a stopped server outlive it (NeoForge keeps them until the next data load) and hold the biome sources, which must not hold their level. */
class BiomeSourceLetsGoTest {
    @BeforeAll
    static void boot() {
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void theLevelOfAKeptBiomeSourceGoes() throws Exception {
        var source = new LegacyBiomeSource(7, HolderSet.empty());
        ServerLevel level = Allocated.of(ServerLevel.class);
        var ref = new WeakReference<>(level);
        source.bind(level);
        assertNotNull(level);
        level = null;
        for (int i = 0; i < 50 && ref.get() != null; i++) {
            System.gc();
            Thread.sleep(20);
        }
        assertNull(ref.get(), "the biome source holds its level");
        assertNotNull(source);
    }
}
