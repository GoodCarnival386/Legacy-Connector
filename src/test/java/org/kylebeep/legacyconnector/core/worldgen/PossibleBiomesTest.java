package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import org.junit.jupiter.api.Test;

/** The numbers of the features, and with them the trees of a seed, must not depend on the order old biomes come out of a map in. */
class PossibleBiomesTest {
    private static Holder<Biome> biome(String id) {
        return Holder.Reference.createStandAlone(new net.minecraft.core.HolderOwner<>() {}, ResourceKey.create(Registries.BIOME, ResourceLocation.parse(id)));
    }

    @Test
    void theOrderIsTheSameHoweverTheBiomesCome() {
        List<Holder<Biome>> game = List.of(biome("minecraft:plains"), biome("minecraft:forest"), biome("minecraft:desert"));
        List<Holder<Biome>> old = new ArrayList<>();
        for (int i = 0; i < 40; i++) old.add(biome("old:biome_" + i));
        List<Holder<Biome>> first = List.copyOf(PossibleBiomes.with(game, old));
        assertEquals(game, first.subList(0, 3), "the game's own keep their places");
        assertEquals(43, first.size());
        for (int i = 0; i < 20; i++) {
            Collections.shuffle(old, new Random(i));
            assertEquals(first, List.copyOf(PossibleBiomes.with(game, old)));
        }
    }

    @Test
    void aBiomeTheSourceAlreadyNamesStaysWhereItIs() {
        List<Holder<Biome>> game = List.of(biome("minecraft:plains"), biome("old:z"), biome("minecraft:desert"));
        assertEquals(game, List.copyOf(PossibleBiomes.with(game, List.of(game.get(1)))));
    }
}
