package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBakery;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.client.OnDemandBakery;

/** The bake event's registry over a map that answers the missing model for every name: a mod sees no model under a name nobody registered, as in 1.12. */
class BakedRegistryOnDemand1122Test {
    @BeforeAll
    static void game() throws Exception {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    /** Lists nothing and is not empty, as a map that bakes on demand. */
    private static Map<net.minecraft.client.resources.model.ModelResourceLocation, BakedModel> lazy(BakedModel missing) {
        Map<net.minecraft.client.resources.model.ModelResourceLocation, BakedModel> put = new HashMap<>();
        return new java.util.AbstractMap<>() {
            @Override
            public BakedModel get(Object key) {
                return put.getOrDefault(key, missing);
            }

            @Override
            public BakedModel put(net.minecraft.client.resources.model.ModelResourceLocation key, BakedModel value) {
                return put.put(key, value);
            }

            @Override
            public boolean isEmpty() {
                return false;
            }

            @Override
            public Set<Entry<net.minecraft.client.resources.model.ModelResourceLocation, BakedModel>> entrySet() {
                return Set.of();
            }
        };
    }

    @Test
    void aNameNobodyRegisteredHasNoModelUntilOneIsPut() {
        BakedModel missing = OnDemandBakery.model("missing");
        var models = lazy(missing);
        models.put(ModelBakery.MISSING_MODEL_VARIANT, missing);
        var registry = new BakedRegistry1122(models);
        var name = new ModelResourceLocation("lctest:item/crab_item", "inventory");
        assertNull(registry.getObject(name));
        assertFalse(registry.containsKey(name));
        registry.putObject(name, Models1122.legacy(OnDemandBakery.model("crab")));
        assertNotNull(registry.getObject(name));
    }

    @Test
    void aRegisteredItemWithoutAModelHasTheMissingOne() {
        BakedModel missing = OnDemandBakery.model("missing");
        var models = lazy(missing);
        models.put(ModelBakery.MISSING_MODEL_VARIANT, missing);
        assertNotNull(new BakedRegistry1122(models).getObject(new ModelResourceLocation("minecraft:stick", "inventory")));
    }

    @Test
    void aMapOfAllModelsAnswersAsBefore() {
        BakedModel missing = OnDemandBakery.model("missing");
        Map<net.minecraft.client.resources.model.ModelResourceLocation, BakedModel> all = new HashMap<>();
        all.put(ModelBakery.MISSING_MODEL_VARIANT, missing);
        assertNull(new BakedRegistry1122(all).getObject(new ModelResourceLocation("lctest:item/crab_item", "inventory")));
        all.put(net.minecraft.client.resources.model.ModelResourceLocation.inventory(net.minecraft.resources.ResourceLocation.parse("lctest:broken")), missing);
        assertNotNull(new BakedRegistry1122(all).getObject(new ModelResourceLocation("lctest:broken", "inventory")));
    }
}
