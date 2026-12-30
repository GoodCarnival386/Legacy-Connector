package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntityFishHook;
import legacyconnector.v1_7_10.net.minecraft.util.WeightedRandom;
import legacyconnector.v1_7_10.net.minecraft.util.WeightedRandomFishable;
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

    /** Forge's private {@code remove(Iterator, Predicate)}: an entry the predicate accepts stays. */
    @Test
    void aFilterNamesTheEntriesThatStay() {
        var before = List.of(List.copyOf(FishingHooks.junk), List.copyOf(FishingHooks.treasure), List.copyOf(FishingHooks.fish));
        try {
            WeightedRandomFishable junk = FishingHooks.junk.get(3), treasure = FishingHooks.treasure.get(2), fish = FishingHooks.fish.get(1);
            FishingHooks.removeJunk(w -> w == junk);
            FishingHooks.removeTreasure(w -> w == treasure);
            FishingHooks.removeFish(w -> w == fish);
            assertEquals(List.of(List.of(junk), List.of(treasure), List.of(fish)), List.of(FishingHooks.junk, FishingHooks.treasure, FishingHooks.fish));
            FishingHooks.removeFish(w -> true);
            assertEquals(List.of(fish), FishingHooks.fish);
        } finally {
            var lists = List.of(FishingHooks.junk, FishingHooks.treasure, FishingHooks.fish);
            for (int i = 0; i < 3; i++) {
                lists.get(i).clear();
                lists.get(i).addAll(before.get(i));
            }
        }
    }
}
