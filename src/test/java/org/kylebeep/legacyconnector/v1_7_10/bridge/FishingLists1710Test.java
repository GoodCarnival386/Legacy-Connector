package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntityFishHook;
import legacyconnector.v1_7_10.net.minecraft.util.WeightedRandom;
import legacyconnector.v1_7_10.net.minecraftforge.common.FishingHooks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.7.10's catches: the fish hook's own lists (sizes and weights of its class file) and Forge's, which start with the same entries. */
class FishingLists1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static int weight(List<?> list) {
        int sum = 0;
        for (Object o : list) sum += ((WeightedRandom.Item) o).itemWeight;
        return sum;
    }

    @Test
    void theHooksListsAreComplete() {
        assertEquals(List.of(11, 6, 4), List.of(EntityFishHook.JUNK.size(), EntityFishHook.VALUABLES.size(), EntityFishHook.FISH.size()));
        assertEquals(List.of(83, 6, 100), List.of(weight(EntityFishHook.JUNK), weight(EntityFishHook.VALUABLES), weight(EntityFishHook.FISH)));
    }

    @Test
    void forgesListsStartWithThem() {
        assertSame(EntityFishHook.FISH.get(0), FishingHooks.fish.get(0));
        assertEquals(EntityFishHook.JUNK, FishingHooks.junk.subList(0, 11));
        assertEquals(EntityFishHook.VALUABLES, FishingHooks.treasure.subList(0, 6));
    }
}
