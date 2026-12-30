package org.kylebeep.legacyconnector.v1_7_10.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.resources.ResourceLocation;
import org.kylebeep.legacyconnector.core.client.ComposedSheets;
import org.kylebeep.legacyconnector.core.client.SheetArt;

/**
 * The enchanting table's sheet up to 1.20.1: the three button states (0, 166), (0, 185) and (0, 204) and the level icons in the rows 223 and
 * 239 became GUI sprites in 1.20.2. Legacy screens draw them from the sheet, so it is composed under a name of its own, again after every resource reload.
 */
public final class LegacyEnchantingSheet {
    static final String PATH = "textures/gui/container/enchanting_table.png";
    private static final ResourceLocation MODERN = ResourceLocation.withDefaultNamespace(PATH);
    private static final ResourceLocation SHEET = ResourceLocation.withDefaultNamespace("textures/gui/legacy_enchanting_table.png");

    private LegacyEnchantingSheet() {}

    /** The composed sheet, or the game's own when it cannot be composed. */
    public static ResourceLocation location() {
        return ComposedSheets.ensure(SHEET, LegacyEnchantingSheet::compose) ? SHEET : MODERN;
    }

    static NativeImage compose() {
        return SheetArt.compose(256, 256, 1, sheet -> {
            sheet.putTexture(PATH, 0, 0);
            String sprites = "container/enchanting_table/";
            sheet.put(sprites + "enchantment_slot", 0, 166);
            sheet.put(sprites + "enchantment_slot_disabled", 0, 185);
            sheet.put(sprites + "enchantment_slot_highlighted", 0, 204);
            for (int i = 0; i < 3; i++) {
                sheet.put(sprites + "level_" + (i + 1), 16 * i, 223);
                sheet.put(sprites + "level_" + (i + 1) + "_disabled", 16 * i, 239);
            }
        });
    }
}
