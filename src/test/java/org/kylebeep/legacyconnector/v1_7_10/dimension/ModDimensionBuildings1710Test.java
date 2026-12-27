package org.kylebeep.legacyconnector.v1_7_10.dimension;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import legacyconnector.v1_12_2.net.minecraft.world.gen.IChunkGenerator;
import legacyconnector.v1_7_10.net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.GenRegionForTests;
import org.kylebeep.legacyconnector.core.worldgen.BuildingsForTests;
import org.kylebeep.legacyconnector.v1_12_2.dimension.LegacyChunkGenerator1122;

/** What the chunk provider of a mod's dimension builds while it populates a chunk is found by {@code /locate}, in 1.7.10's dimensions and in 1.12.2's. */
class ModDimensionBuildings1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** A mod's provider that builds a tower in the chunk it populates. */
    private static <T> T provider(Class<T> type, BuildingsForTests buildings) {
        InvocationHandler calls = (proxy, method, args) -> switch (method.getName()) {
            case "populate" -> {
                buildings.build(3, 70, 5);
                yield null;
            }
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> proxy == args[0];
            case "toString" -> "a mod's provider";
            default -> null;
        };
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, calls));
    }

    @Test
    void inA1710Dimension() throws Exception {
        var region = GenRegionForTests.empty();
        try (var buildings = new BuildingsForTests(region)) {
            var generator = new LegacyChunkGenerator(100, null);
            Allocated.set(generator, LegacyChunkGenerator.class, "legacy", provider(IChunkProvider.class, buildings));
            generator.populate(region, region.getChunk(0, 0), false);
            assertEquals("4 6", buildings.found());
        }
    }

    @Test
    void inA1122Dimension() throws Exception {
        var region = GenRegionForTests.empty();
        try (var buildings = new BuildingsForTests(region)) {
            var generator = new LegacyChunkGenerator1122(100, null);
            Allocated.set(generator, LegacyChunkGenerator1122.class, "legacy", provider(IChunkGenerator.class, buildings));
            var decorate = LegacyChunkGenerator1122.class.getDeclaredMethod("decorate", WorldGenLevel.class, ChunkAccess.class);
            decorate.setAccessible(true);
            decorate.invoke(generator, region, region.getChunk(0, 0));
            assertEquals("4 6", buildings.found());
        }
    }
}
