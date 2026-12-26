package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;

/**
 * The armour piece whose layer is being drawn. 1.20.1's {@code HumanoidArmorLayer.renderModel} took the item and whether it is drawn with the inner
 * (leggings) model; 1.21.1's takes the model, colour and texture only. The game asks NeoForge for the layer's texture with both right before that call
 * ({@code ClientHooksArmorTextureMixin} notes them), and mods' hooks of the old method get them back from here (mixin-targets.tsv). Render thread only.
 */
public final class ArmorPieceDrawn {
    private ArmorPieceDrawn() {}

    private static ArmorItem item;
    private static boolean inner;

    public static void note(Item drawn, boolean innerModel) {
        item = drawn instanceof ArmorItem a ? a : null;
        inner = innerModel;
    }

    /** The piece, or null when what was drawn last is no armour item. */
    public static ArmorItem item() {
        return item;
    }

    public static boolean inner() {
        return inner;
    }
}
