package org.kylebeep.legacyconnector.v1_17_1.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_16_5.world.Decoratables1165;

/** 1.16's {@code FeatureSpread.of(-1, 4)}: -1 to 3 plants, none for -1 and for 0. */
class NegativeCounts1171Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** The one modifier of the decorator, after it was written as data and read again. */
    private static PlacementModifier written(List<PlacementModifier> modifiers) {
        assertEquals(1, modifiers.size());
        var json = PlacementModifier.CODEC.encodeStart(JsonOps.INSTANCE, modifiers.getFirst()).getOrThrow();
        return PlacementModifier.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
    }

    private static int[] amounts(PlacementModifier modifier) {
        int[] n = new int[5];
        for (int seed = 0; seed < 20000; seed++) n[(int) modifier.getPositions(null, RandomSource.create(seed), BlockPos.ZERO).count()]++;
        return n;
    }

    private static void often(PlacementModifier modifier) {
        // 1.16's FeatureSpread: base + nextInt(spread + 1)
        int[] old = new int[5];
        for (int seed = 0; seed < 20000; seed++) old[Math.max(0, -1 + new Random(seed).nextInt(5))]++;
        assertEquals(java.util.Arrays.toString(old), java.util.Arrays.toString(amounts(modifier)));
    }

    @Test
    void aCountThatStartsBelowZeroIsWrittenAsDataAndKeepsItsChances() {
        UniformInt count = UniformInt.of(-1, 3);
        often(written(((ConfiguredDecorator1171) Decoratables1165.count(ConfiguredDecorator1171.of(), count)).modifiers()));
        often(written(ConfiguredDecorator1171.of().count((IntProvider) count).modifiers()));
    }

    @Test
    void aCountBelowOnePlacesNothing() {
        for (PlacementModifier m : List.of(written(ConfiguredDecorator1171.of().count(-2).modifiers()), written(ConfiguredDecorator1171.of().count(UniformInt.of(-3, 0)).modifiers())))
            assertEquals(20000, amounts(m)[0]);
        assertTrue(written(ConfiguredDecorator1171.of().count(2).modifiers()).getPositions(null, RandomSource.create(1), BlockPos.ZERO).count() == 2);
    }
}
