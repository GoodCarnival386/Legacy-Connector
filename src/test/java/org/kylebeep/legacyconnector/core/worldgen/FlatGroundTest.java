package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.lang.reflect.Proxy;
import net.minecraft.world.level.LevelAccessor;
import org.junit.jupiter.api.Test;

/** Where a flat world's ground is, from a level that only knows how deep it goes. */
class FlatGroundTest {
    private static LevelAccessor levelFrom(int min) {
        return (LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(), new Class<?>[] {LevelAccessor.class}, (self, method, args) -> {
            if (method.getName().equals("getMinBuildHeight")) return min;
            throw new UnsupportedOperationException(method.getName());
        });
    }

    @Test
    void aFlatWorldThatGoesBelowZeroHasItsGroundThere() {
        assertEquals(-60, FlatGround.spawnHeight(levelFrom(-64)));
    }

    @Test
    void theOldWorldsKeepFour() {
        assertEquals(4, FlatGround.spawnHeight(levelFrom(0)));
        assertEquals(4, FlatGround.spawnHeight(null));
        assertFalse(FlatGround.belowZero(levelFrom(0)));
        assertFalse(FlatGround.belowZero(levelFrom(-64)), "not a server's view: nothing to ask what generates it");
        assertFalse(FlatGround.belowZero(null));
    }
}
