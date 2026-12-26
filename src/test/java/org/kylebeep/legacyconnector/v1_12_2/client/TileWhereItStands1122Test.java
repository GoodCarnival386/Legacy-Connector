package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.util.BlockRenderLayer;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** What a mod that draws a moving group of blocks calls: the tile entity drawn at its own place, and the layers of the world it draws in. */
class TileWhereItStands1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    static class Moved extends TileEntity {}

    @Test
    void theTileEntityIsDrawnAtItsPlaceSeenFromTheRenderPosition() {
        List<String> drawn = new ArrayList<>();
        var tiles = TileEntityRendererDispatcher.instance;
        tiles.mcc$register(Moved.class, new TileEntitySpecialRenderer<Moved>() {
            @Override
            public void render(Moved te, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
                drawn.add(x + " " + y + " " + z + " " + destroyStage);
            }
        });
        double[] before = {TileEntityRendererDispatcher.staticPlayerX, TileEntityRendererDispatcher.staticPlayerY, TileEntityRendererDispatcher.staticPlayerZ,
                tiles.entityX, tiles.entityY, tiles.entityZ};
        try {
            TileEntityRendererDispatcher.staticPlayerX = 8.5D;
            TileEntityRendererDispatcher.staticPlayerY = 64.0D;
            TileEntityRendererDispatcher.staticPlayerZ = -3.0D;
            tiles.entityX = 8.5D;
            tiles.entityY = 64.0D;
            tiles.entityZ = -3.0D;
            var te = new Moved();
            te.setPos(new BlockPos(10, 65, -5));
            tiles.render(te, 0.5F, -1);
            assertEquals(List.of("1.5 1.0 -2.0 -1"), drawn);

            te.setPos(new BlockPos(200, 65, -5)); // over 64 blocks away
            tiles.render(te, 0.5F, -1);
            assertEquals(1, drawn.size());
        } finally {
            TileEntityRendererDispatcher.staticPlayerX = before[0];
            TileEntityRendererDispatcher.staticPlayerY = before[1];
            TileEntityRendererDispatcher.staticPlayerZ = before[2];
            tiles.entityX = before[3];
            tiles.entityY = before[4];
            tiles.entityZ = before[5];
        }
    }

    @Test
    void theStagesOfTheLayers() {
        assertEquals(BlockRenderLayer.SOLID, WorldPasses1122.layerOf(Stage.AFTER_SOLID_BLOCKS));
        assertEquals(BlockRenderLayer.CUTOUT_MIPPED, WorldPasses1122.layerOf(Stage.AFTER_CUTOUT_MIPPED_BLOCKS_BLOCKS));
        assertEquals(BlockRenderLayer.CUTOUT, WorldPasses1122.layerOf(Stage.AFTER_CUTOUT_BLOCKS));
        assertEquals(BlockRenderLayer.TRANSLUCENT, WorldPasses1122.layerOf(Stage.AFTER_TRANSLUCENT_BLOCKS));
        assertNull(WorldPasses1122.layerOf(Stage.AFTER_LEVEL));
    }

    /** Without a mod's mixin on the renderer nothing runs for it. */
    @Test
    void noPassesWithoutAMixin() {
        assertFalse(org.kylebeep.legacyconnector.v1_12_2.entity.MixedViews1122.isMixed(legacyconnector.v1_12_2.net.minecraft.client.renderer.RenderGlobal.class));
    }
}
