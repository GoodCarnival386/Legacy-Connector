package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BannerPattern;
import org.junit.jupiter.api.Test;

/** A switch over banner patterns: each vanilla pattern has its own index inside the table, another pattern one behind them. */
class BannerOrdinal1165Test {
    @Test
    void indicesAreDistinctAndFollowTheVanillaList() {
        BannerPattern[] vanilla = Banners1165.builtIn();
        assertTrue(vanilla.length >= 41);
        for (int i = 0; i < vanilla.length; i++) {
            assertEquals(i, Banners1165.ordinal(vanilla[i]));
            assertEquals(i, Banners1165.ordinal(new BannerPattern(vanilla[i].assetId(), "another key")));
        }
        assertEquals(vanilla.length, Banners1165.ordinal(new BannerPattern(ResourceLocation.fromNamespaceAndPath("testmod", "own"), "x")));
    }
}
