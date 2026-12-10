package legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity;

import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;

/** Draws items whose model is "built in" (Item.setTileEntityItemStackRenderer); the base renderer draws nothing for mod items. */
public class TileEntityItemStackRenderer {
    public static TileEntityItemStackRenderer instance = new TileEntityItemStackRenderer();

    public void renderByItem(ItemStack itemStackIn) {
        if (org.kylepitcock.legacyconnector.v1_12_2.client.CoremodSitesRender1122b.ITEM_RENDER_STACK.listed()) org.kylepitcock.legacyconnector.v1_12_2.client.CoremodSitesRender1122b.fire(org.kylepitcock.legacyconnector.v1_12_2.client.CoremodSitesRender1122b.ITEM_RENDER_STACK, itemStackIn); // coremod hook site (no-op unless listed)
        renderByItem(itemStackIn, 1.0F);
    }

    public void renderByItem(ItemStack itemStackIn, float partialTicks) {
    }
}
