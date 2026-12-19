package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * A mod's pool subclass called {@code super(name, fallback, elements)}; 1.21.1's pool has no name, so the constructor's post hook keeps it, and
 * {@code getName()} answers it (never null: a pool the layer knows no name for answers the empty pool's).
 */
class PoolSubclassName1192Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void aSubclassKeepsTheNameItGaveItsSuperCall() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("examplemod", "village/houses");
        StructureTemplatePool pool = new StructureTemplatePool(Pools1192.fallbackHolder(ResourceLocation.withDefaultNamespace("empty")), List.of());
        Pools1192.named(pool, id);
        assertEquals(id, Pools1192.getName(pool));
    }

    @Test
    void aPoolWithoutAKnownNameIsNeverNull() {
        StructureTemplatePool pool = new StructureTemplatePool(Pools1192.fallbackHolder(ResourceLocation.withDefaultNamespace("empty")), List.of());
        assertEquals(net.minecraft.data.worldgen.Pools.EMPTY.location(), Pools1192.getName(pool));
    }
}
