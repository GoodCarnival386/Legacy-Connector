package org.kylebeep.legacyconnector.v1_14_4.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A mod's plant that extends the plain bush class has no block of the game to copy its see-through layer from (Biomes O' Plenty's grass, drawn on black). */
class LayersClient1144Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void theGamesClassesAnswerTheirOldLayer() {
        assertEquals(BlockLayer1144.CUTOUT, LayersClient1144.inherited(BushBlock.class));
        assertEquals(BlockLayer1144.CUTOUT, LayersClient1144.inherited(FlowerBlock.class), "from the bush class above it");
        assertEquals(BlockLayer1144.CUTOUT, LayersClient1144.inherited(DoorBlock.class));
        assertEquals(BlockLayer1144.TRANSLUCENT, LayersClient1144.inherited(StainedGlassPaneBlock.class), "its own, not the bars' above it");
        assertEquals(BlockLayer1144.SOLID, LayersClient1144.inherited(Block.class));
    }
}
