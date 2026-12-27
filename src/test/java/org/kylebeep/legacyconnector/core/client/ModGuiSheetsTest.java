package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class ModGuiSheetsTest {
    private static final String SPRITES = "assets/minecraft/textures/gui/sprites/";

    @Test
    void aPaintedButtonOfALargeSheetIsTheButtonAndItsSlider() throws Exception {
        BufferedImage sheet = new BufferedImage(1024, 1024, BufferedImage.TYPE_INT_ARGB);
        for (int y = 66 * 4; y < 86 * 4; y++) for (int x = 0; x < 800; x++) sheet.setRGB(x, y, x < 400 ? 0xFFFF0000 : 0xFF0000FF);
        Map<String, byte[]> out = ModGuiSheets.cut("widgets", sheet, ModGuiSheets.widgets(), Set.of());
        assertEquals(Set.of(SPRITES + "widget/button.png", SPRITES + "widget/button.png.mcmeta", SPRITES + "widget/slider_handle.png",
                SPRITES + "widget/slider_handle.png.mcmeta"), out.keySet());
        BufferedImage button = ImageIO.read(new ByteArrayInputStream(out.get(SPRITES + "widget/button.png")));
        assertEquals(800, button.getWidth());
        assertEquals(80, button.getHeight());
        BufferedImage handle = ImageIO.read(new ByteArrayInputStream(out.get(SPRITES + "widget/slider_handle.png")));
        assertEquals(32, handle.getWidth());
        assertEquals(0xFFFF0000, handle.getRGB(15, 40));
        assertEquals(0xFF0000FF, handle.getRGB(16, 40));
        String meta = new String(out.get(SPRITES + "widget/button.png.mcmeta"), StandardCharsets.UTF_8);
        assertTrue(meta.contains("\"width\":200,\"height\":20,\"border\":{\"left\":99,"), meta);
    }

    @Test
    void minecraftsOldArtStaysAsTheGameHasItNow() throws Exception {
        BufferedImage sheet = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < 182; x++) sheet.setRGB(x, 5, 0xFF00FF00);
        var hotbar = ModGuiSheets.widgets().get(0);
        assertEquals(Set.of(SPRITES + "hud/hotbar.png"), ModGuiSheets.cut("widgets", sheet, ModGuiSheets.widgets(), Set.of()).keySet());
        String known = ModGuiSheets.line("widgets", hotbar, sheet.getRGB(0, 0, 182, 22, null, 0, 182));
        assertTrue(ModGuiSheets.cut("widgets", sheet, ModGuiSheets.widgets(), Set.of(known)).isEmpty());
    }

    @Test
    void everyPartHasAFingerprint() throws Exception {
        Set<String> known = ModGuiSheets.fingerprints().stream().map(l -> l.substring(0, l.lastIndexOf(' '))).collect(Collectors.toSet());
        for (var c : ModGuiSheets.widgets()) assertTrue(known.contains("widgets " + c.x() + " " + c.y() + " " + c.width() + " " + c.height()), c.toString());
        for (var c : ModGuiSheets.icons()) assertTrue(known.contains("icons " + c.x() + " " + c.y() + " " + c.width() + " " + c.height()), c.toString());
    }
}
