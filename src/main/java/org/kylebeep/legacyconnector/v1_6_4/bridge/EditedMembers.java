package org.kylebeep.legacyconnector.v1_6_4.bridge;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.item.Item;

/**
 * The run-time side of the loader's {@code EditedMembers}: the numbered sprite sheets a jar mod's edited renderers drew from ({@code /gui/items1.png},
 * {@code /terrain2.png}; 0 is the game's own sheet) are the sheets its items and blocks name.
 */
public final class EditedMembers {
    private EditedMembers() {}

    public static String sheetFile(String prefix, int number) {
        return prefix + (number == 0 ? "" : Integer.toString(number)) + ".png";
    }

    /** The field an added sheet getter reads was written. */
    public static void sheet(Object owner, int number, String prefix) {
        if (owner instanceof Item item) item.setTextureFile(sheetFile(prefix, number));
        else if (owner instanceof Block block) block.setTextureFile(sheetFile(prefix, number));
    }
}
