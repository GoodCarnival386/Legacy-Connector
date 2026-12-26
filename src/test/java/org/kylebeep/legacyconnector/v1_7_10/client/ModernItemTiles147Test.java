package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.TextureAtlasSprite;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_6_4.bridge.SpriteSheets147;

/** An item newer than 1.4.7's sheets, drawn by a mod from its index as TubeStuff's block breaker draws the tool it holds (#310). */
class ModernItemTiles147Test {
    @BeforeAll
    static void game(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) {
        if (net.neoforged.fml.loading.FMLPaths.GAMEDIR.get() == null) net.neoforged.fml.loading.FMLPaths.loadAbsolutePaths(dir);
        GameForTests.boot();
    }

    private static int index(String sprite, String sheet) {
        return SpriteSheets147.indexOf(TextureAtlasSprite.makeAtlasSprite(sprite), sheet);
    }

    @Test
    void aNewItemHasATileOfItsOwn() {
        int axe = index("minecraft:item/netherite_axe", SpriteSheets147.ITEMS), copper = index("minecraft:item/raw_copper", SpriteSheets147.ITEMS);
        assertTrue(axe > 255 && copper > 255, axe + " " + copper);
        assertNotEquals(axe, copper);
        assertEquals(axe, index("minecraft:item/netherite_axe", SpriteSheets147.ITEMS));
        assertEquals("minecraft:item/netherite_axe", SpriteSheets147.icon(SpriteSheets147.ITEMS, axe, false).mcc$modernName());
        // the position a mod computes from the index is the tile again
        assertEquals(axe, SpriteSheets147.tileAt(SpriteSheets147.ITEMS, (axe % 16 * 16 + 8) / 256.0, (axe / 16 * 16 + 8) / 256.0));
    }

    @Test
    void oneSpriteOnTwoSheets() {
        index("minecraft:block/copper_block", SpriteSheets147.ITEMS);
        index("minecraft:block/raw_gold_block", SpriteSheets147.TERRAIN);
        int block = index("minecraft:block/copper_block", SpriteSheets147.TERRAIN);
        assertEquals("minecraft:block/copper_block", SpriteSheets147.spriteId(SpriteSheets147.TERRAIN, block, true));
        SpriteSheets147.icon(SpriteSheets147.TERRAIN, block, true);
        int item = index("minecraft:block/copper_block", SpriteSheets147.ITEMS);
        assertEquals("minecraft:block/copper_block", SpriteSheets147.spriteId(SpriteSheets147.ITEMS, item, false));
    }

    @Test
    void anOldItemKeepsItsTile() {
        assertEquals(SpriteSheets147.itemsIndexOf("iron_ingot"), index("minecraft:item/iron_ingot", SpriteSheets147.ITEMS));
        assertEquals(0, index("minecraft:missingno", SpriteSheets147.ITEMS));
        assertEquals(0, SpriteSheets147.indexOf(null, false));
    }

    /** The calls of the breaker's renderer: the right side of the picture, where a tool has its head, lies on the side the breaker faces. */
    @Test
    void theToolsHeadPointsWhereTheBreakerFaces() {
        float[] turn = {0, 180, -90, 90};
        double[][] facing = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        int index = index("minecraft:item/netherite_axe", SpriteSheets147.ITEMS);
        float left = index % 16 * 16 / 256.0F, right = (index % 16 * 16 + 15.99F) / 256.0F;
        for (int side = 0; side < 4; side++) {
            RenderContext.Capture capture = RenderContext.beginCapture();
            Tessellator t = Tessellator.mcc$get$instance();
            try {
                GL11.glPushMatrix();
                if (turn[side] != 0) GL11.glRotatef(turn[side], 0, 1, 0);
                GL11.glRotatef(0, 0, 0, 1);
                GL11.glScalef(-1, 1, 1);
                GL11.glTranslatef(-0.5F, -0.5F, 0);
                t.startDrawingQuads();
                t.addVertexWithUV(0, 1, 0, right, 0);
                t.addVertexWithUV(1, 1, 0, left, 0);
                t.addVertexWithUV(1, 0, 0, left, 1);
                t.addVertexWithUV(0, 0, 0, right, 1);
                t.draw();
                GL11.glPopMatrix();
                assertEquals(1, capture.size());
                for (int corner = 0; corner < 4; corner++) {
                    double along = capture.get(0, corner, 0) * facing[side][0] + capture.get(0, corner, 2) * facing[side][1];
                    assertEquals(capture.get(0, corner, 3) > (left + right) / 2 ? 0.5 : -0.5, along, 1.0E-5, "side " + side + " corner " + corner);
                }
            } finally {
                t.mcc$reset();
                RenderContext.endCapture();
            }
        }
    }
}
