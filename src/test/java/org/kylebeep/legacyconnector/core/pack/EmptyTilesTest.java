package org.kylebeep.legacyconnector.core.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.ByteArrayInputStream;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class EmptyTilesTest {
    private static final List<String> SHIPPED = List.of("assets/legacy147/textures/blocks/gfx_bees_liquids_png/0.png",
            "assets/legacy147/textures/blocks/gfx_bees_liquids_png/17.png", "assets/bees/lang/en_us.json");

    @Test
    void aTileTheSheetWasCutWithoutGetsAFile() {
        assertEquals("assets/legacy147/textures/blocks/gfx_bees_liquids_png/16.png",
                EmptyTiles.missing("legacy147:blocks/gfx_bees_liquids_png/16", SHIPPED));
    }

    @Test
    void everythingElseStaysAsItIs() {
        assertNull(EmptyTiles.missing("legacy147:blocks/gfx_bees_liquids_png/17", SHIPPED)); // cut
        assertNull(EmptyTiles.missing("legacy147:blocks/gfx_bees_items_png/3", SHIPPED)); // a sheet the mod does not have
        assertNull(EmptyTiles.missing("legacy147:blocks/override/gfx_bees_wand_png", SHIPPED));
        assertNull(EmptyTiles.missing("legacy147:blocks/gfx_bees_liquids_png/300", SHIPPED)); // not a tile of the sheet
        assertNull(EmptyTiles.missing("minecraft:item/stick", SHIPPED));
    }

    @Test
    void thePictureIsSeeThrough() throws Exception {
        var image = ImageIO.read(new ByteArrayInputStream(EmptyTiles.picture()));
        assertEquals(16, image.getWidth());
        assertEquals(0, image.getRGB(8, 8) >>> 24);
    }
}
