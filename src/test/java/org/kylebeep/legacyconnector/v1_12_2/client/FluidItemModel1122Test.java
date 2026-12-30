package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureAtlasSprite;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.ModelFluid;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Forge's fluid model without a block state is one flat quad; the fluid of a placed block is drawn by the game, not by the model. */
class FluidItemModel1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theVariantsTransformPosesTheItem() {
        var still = new TextureAtlasSprite("test:still") {};
        still.initSprite(16, 16, 0, 0, false);
        var merged = com.google.gson.JsonParser.parseString("{\"mcc$transform\": \"forge:default-item\"}").getAsJsonObject();
        var model = ModelFluid.LAVA.mcc$bake(CustomModels1122.variantState(ModelFluid.LAVA, merged), DefaultVertexFormats.ITEM, name -> still, -1);
        assertEquals(-1, model.getQuads(null, EnumFacing.SOUTH, 0).get(0).getTintIndex());
        var ground = legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType.GROUND;
        var pose = model.handlePerspective(ground).getRight();
        org.junit.jupiter.api.Assertions.assertNotNull(pose);
        assertEquals(0.5F, pose.m00, 1.0E-5F);
        var plain = ModelFluid.LAVA.bake(ModelFluid.LAVA.getDefaultState(), DefaultVertexFormats.ITEM, name -> still);
        org.junit.jupiter.api.Assertions.assertNull(plain.handlePerspective(ground).getRight());
        assertEquals(0, plain.getQuads(null, EnumFacing.SOUTH, 0).get(0).getTintIndex());
    }

    @Test
    void theItemIsOneFlatQuadOfTheStillTexture() {
        var still = new TextureAtlasSprite("test:still") {};
        still.initSprite(16, 16, 0, 0, false);
        var model = ModelFluid.LAVA.bake(ModelFluid.LAVA.getDefaultState(), DefaultVertexFormats.ITEM, name -> still);
        assertEquals(1, model.getQuads(null, EnumFacing.SOUTH, 0).size());
        int[] data = model.getQuads(null, EnumFacing.SOUTH, 0).get(0).getVertexData();
        float[][] corners = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
        for (int v = 0; v < 4; v++) {
            assertEquals(corners[v][0], Float.intBitsToFloat(data[v * 7]), "x of " + v);
            assertEquals(corners[v][1], Float.intBitsToFloat(data[v * 7 + 1]), "y of " + v);
            assertEquals(0, Float.intBitsToFloat(data[v * 7 + 2]), "z of " + v);
        }
        assertTrue(model.getQuads(null, null, 0).isEmpty());
        assertTrue(model.getQuads(Blocks.LAVA.getDefaultState(), EnumFacing.SOUTH, 0).isEmpty(), "a placed fluid");
    }
}
