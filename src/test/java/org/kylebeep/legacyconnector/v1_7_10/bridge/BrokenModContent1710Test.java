package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import legacyconnector.v1_7_10.net.minecraft.world.WorldProvider;
import legacyconnector.v1_7_10.net.minecraft.world.WorldType;
import legacyconnector.v1_7_10.net.minecraftforge.common.DimensionManager;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.dimension.LegacyDimensions;

/** What one mod's failing code costs the others while the layer registers for all of them (1.4.7 to 1.7.10). */
class BrokenModContent1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    public static class Broken extends WorldProvider {
        public Broken() {
            throw new AssertionError("test");
        }

        @Override
        public String getDimensionName() {
            return "Broken";
        }
    }

    public static class Whole extends WorldProvider {
        @Override
        public String getDimensionName() {
            return "Whole";
        }
    }

    @Test
    void aFailingProviderCostsNoOtherDimension() {
        DimensionManager.registerProviderType(7411, Broken.class, false);
        DimensionManager.registerProviderType(7412, Whole.class, false);
        DimensionManager.registerDimension(7411, 7411);
        DimensionManager.registerDimension(7412, 7412);
        try {
            Map<String, Supplier<byte[]>> out = new HashMap<>();
            LegacyDimensions.contribute(out);
            for (int id : new int[] {7411, 7412}) {
                var key = LegacyDimensions.id(id);
                assertTrue(out.containsKey("data/" + key.getNamespace() + "/dimension/" + key.getPath() + ".json"), "a save may hold chunks of " + key);
            }
        } finally {
            DimensionManager.unregisterDimension(7411);
            DimensionManager.unregisterDimension(7412);
            DimensionManager.unregisterProviderType(7411);
            DimensionManager.unregisterProviderType(7412);
        }
    }

    @Test
    void aFailingWorldTypeCostsNoOther() {
        var before = WorldType.worldTypes.clone();
        try {
            new WorldType("brokenname") {
                @Override
                public String getTranslateName() {
                    throw new IllegalStateException("test");
                }
            };
            new WorldType("brokenask") {
                @Override
                public boolean getCanBeCreated() {
                    throw new IllegalStateException("test");
                }
            };
            var whole = new WorldType("wholetype") {};
            assertTrue(LegacyWorldPresets.modTypes().contains(whole));
            Map<String, Supplier<byte[]>> out = new HashMap<>();
            LegacyWorldPresets.contributeData(out);
            assertTrue(out.keySet().stream().anyMatch(k -> k.endsWith("/wholetype.json")), out.keySet().toString());
            assertTrue(out.keySet().stream().noneMatch(k -> k.contains("broken")), out.keySet().toString());
            LegacyWorldPresets.registerNames();
        } finally {
            WorldType.worldTypes = before;
        }
    }
}
