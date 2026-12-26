package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import legacyconnector.v1_12_2.net.minecraft.world.DimensionType;
import legacyconnector.v1_12_2.net.minecraft.world.WorldProvider;
import legacyconnector.v1_12_2.net.minecraft.world.WorldType;
import legacyconnector.v1_12_2.net.minecraftforge.common.DimensionManager;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.dimension.Dimensions1122;

/** What one mod's failing code costs the others while the layer registers for all of them (1.8.9 to 1.12.2). */
class BrokenModContent1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    public static class Broken extends WorldProvider {
        public Broken() {
            throw new AssertionError("test");
        }

        @Override
        public DimensionType getDimensionType() {
            return DimensionType.OVERWORLD;
        }
    }

    public static class Whole extends WorldProvider {
        @Override
        public DimensionType getDimensionType() {
            return DimensionType.OVERWORLD;
        }
    }

    @Test
    void aFailingProviderCostsNoOtherDimension() {
        var type7411 = DimensionType.register("Broken", "_test", 7411, Broken.class, false);
        var type7412 = DimensionType.register("Whole", "_test", 7412, Whole.class, false);
        DimensionManager.registerDimension(7411, type7411);
        DimensionManager.registerDimension(7412, type7412);
        try {
            Map<String, Supplier<byte[]>> out = new HashMap<>();
            Dimensions1122.contribute(out);
            for (int id : new int[] {7411, 7412}) {
                var key = Dimensions1122.id(id);
                assertTrue(out.containsKey("data/" + key.getNamespace() + "/dimension/" + key.getPath() + ".json"), "a save may hold chunks of " + key);
            }
        } finally {
            DimensionManager.unregisterDimension(7411);
            DimensionManager.unregisterDimension(7412);
        }
    }

    @Test
    void aFailingWorldTypeCostsNoOther() {
        var before = WorldType.WORLD_TYPES.clone();
        try {
            new WorldType("brokenname") {
                @Override
                public String getTranslationKey() {
                    throw new IllegalStateException("test");
                }
            };
            new WorldType("brokenask") {
                @Override
                public boolean canBeCreated() {
                    throw new IllegalStateException("test");
                }
            };
            var whole = new WorldType("wholetype") {};
            assertTrue(LegacyWorldPresets1122.modTypes().contains(whole));
            Map<String, Supplier<byte[]>> out = new HashMap<>();
            LegacyWorldPresets1122.contribute(out);
            assertTrue(out.keySet().stream().anyMatch(k -> k.endsWith("/wholetype.json")), out.keySet().toString());
            assertTrue(out.keySet().stream().noneMatch(k -> k.contains("broken")), out.keySet().toString());
            LegacyWorldPresets1122.registerNames();
        } finally {
            WorldType.WORLD_TYPES = before;
        }
    }
}
