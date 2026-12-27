package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** The game's container sheets as 1.7.10 and 1.12.2 had them: the parts that are sprites of their own today are back in their places. */
class LegacyContainerSheets1710Test {
    @org.junit.jupiter.api.BeforeAll
    static void gameFolder(@org.junit.jupiter.api.io.TempDir java.nio.file.Path gameDir) {
        if (net.neoforged.fml.loading.FMLPaths.GAMEDIR.get() == null) net.neoforged.fml.loading.FMLPaths.loadAbsolutePaths(gameDir);
    }

    /** Every texture is one pixel in a colour of its own. */
    private static byte[] pixel(String path) {
        try {
            var image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
            image.setRGB(0, 0, colour(path));
            var bytes = new ByteArrayOutputStream();
            ImageIO.write(image, "png", bytes);
            return bytes.toByteArray();
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static int colour(String path) {
        return 0xFF000000 | path.hashCode();
    }

    private static BufferedImage sheet(String container) throws IOException {
        Map<String, Supplier<byte[]>> out = new HashMap<>();
        LegacyGuiTextures.containerSheets(out, LegacyContainerSheets1710Test::pixel);
        var at = TextureLocations.modern("minecraft", "textures/gui/container/" + container + ".png");
        var png = out.get("assets/minecraft/" + at.getPath());
        assertNotNull(png, "the sheet that is bound for " + container + " exists");
        return ImageIO.read(new ByteArrayInputStream(png.get()));
    }

    private static void part(BufferedImage sheet, int x, int y, String sprite) {
        assertEquals(colour("textures/gui/sprites/container/" + sprite + ".png"), sheet.getRGB(x, y), sprite);
    }

    @Test
    void theAnvilHasItsNameFieldAndCross() throws IOException {
        var sheet = sheet("anvil");
        part(sheet, 0, 166, "anvil/text_field");
        part(sheet, 0, 182, "anvil/text_field_disabled");
        part(sheet, 176, 0, "anvil/error");
    }

    @Test
    void theEnchantingTableHasItsRowsAndLevels() throws IOException {
        var sheet = sheet("enchanting_table");
        part(sheet, 0, 166, "enchanting_table/enchantment_slot");
        part(sheet, 0, 185, "enchanting_table/enchantment_slot_disabled");
        part(sheet, 0, 204, "enchanting_table/enchantment_slot_highlighted");
        part(sheet, 32, 223, "enchanting_table/level_3");
        part(sheet, 16, 239, "enchanting_table/level_2_disabled");
    }

    @Test
    void theHorseHasItsSlotsAndTheBeaconItsButtons() throws IOException {
        var horse = sheet("horse");
        part(horse, 0, 166, "horse/chest_slots");
        part(horse, 18, 220, "horse/saddle_slot");
        part(horse, 0, 220, "horse/armor_slot");
        var beacon = sheet("beacon");
        part(beacon, 44, 219, "beacon/button_disabled");
        part(beacon, 90, 220, "beacon/confirm");
        part(beacon, 112, 220, "beacon/cancel");
    }

    @Test
    void theFurnaceAndTheBrewingStandKeepTheirs() throws IOException {
        part(sheet("furnace"), 176, 14, "furnace/burn_progress");
        part(sheet("brewing_stand"), 176, 29, "brewing_stand/fuel_length");
    }
}
