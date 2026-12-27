package legacyconnector.v1_12_2.net.minecraft.world.storage.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

import com.google.common.cache.LoadingCache;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.WorldStateReset;

class LootManagerLifetimeTest {
    @Test
    @SuppressWarnings("unchecked")
    void stopInvalidatesCompatibilityCacheAndReleasesItsFacade() throws Exception {
        var manager = LootTableManager.mcc$loading();
        var cacheField = LootTableManager.class.getDeclaredField("registeredLootTables");
        cacheField.setAccessible(true);
        var cache = (LoadingCache<ResourceLocation, LootTable>) cacheField.get(manager);
        cache.put(new ResourceLocation("minecraft", "empty"), LootTable.EMPTY_LOOT_TABLE);
        assertEquals(1, cache.size());

        WorldStateReset.serverStopped();

        assertEquals(0, cache.size());
        assertNotSame(manager, LootTableManager.mcc$loading());
    }
}