package legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity;

import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;

/** Draws items whose model is "built in" (Item.setTileEntityItemStackRenderer); the base renderer draws nothing for mod items. */
public class TileEntityItemStackRenderer {
    /** The game's own renderer (draws nothing here); {@link #instance} starts as it and mods replace the field by a wrapper (Botania's pylon). */
    public static final TileEntityItemStackRenderer mcc$default = new TileEntityItemStackRenderer();
    public static TileEntityItemStackRenderer instance = mcc$default;

    public void renderByItem(ItemStack itemStackIn) {
        renderByItem(itemStackIn, 1.0F);
    }

    public void renderByItem(ItemStack itemStackIn, float partialTicks) {
    }
}
