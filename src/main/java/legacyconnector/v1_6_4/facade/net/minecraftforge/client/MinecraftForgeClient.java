package legacyconnector.v1_6_4.facade.net.minecraftforge.client;

import legacyconnector.v1_6_4.net.minecraft.util.Ids;
import legacyconnector.v1_7_10.net.minecraft.item.Item;

/** Facade of the 1.7.10 shim's {@code MinecraftForgeClient} for 1.6.4 mods: registrations keyed by item id. See {@code Hierarchy.facadeOf}. */
public final class MinecraftForgeClient {
    private MinecraftForgeClient() {}

    public static void registerItemRenderer(int itemId, legacyconnector.v1_7_10.net.minecraftforge.client.IItemRenderer renderer) {
        Item item = Ids.item(itemId);
        if (item != null) legacyconnector.v1_7_10.net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(item,
                renderer != null && "1.4.7".equals(Ids.versionOf(renderer.getClass())) ? held(renderer) : renderer);
    }

    /** Forge 1.4.7 had one form for both hands' views: a renderer written for it does not know {@code EQUIPPED_FIRST_PERSON} and declined it. */
    static legacyconnector.v1_7_10.net.minecraftforge.client.IItemRenderer held(legacyconnector.v1_7_10.net.minecraftforge.client.IItemRenderer renderer) {
        return new legacyconnector.v1_7_10.net.minecraftforge.client.IItemRenderer() {
            private static ItemRenderType form(ItemRenderType type) {
                return type == ItemRenderType.EQUIPPED_FIRST_PERSON ? ItemRenderType.EQUIPPED : type;
            }

            @Override
            public boolean handleRenderType(legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack, ItemRenderType type) {
                return renderer.handleRenderType(stack, form(type));
            }

            @Override
            public boolean shouldUseRenderHelper(ItemRenderType type, legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack, ItemRendererHelper helper) {
                return renderer.shouldUseRenderHelper(form(type), stack, helper);
            }

            @Override
            public void renderItem(ItemRenderType type, legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack, Object... data) {
                synchronized (renderer) { // it may be a block renderer too, which mesh threads lock
                    renderer.renderItem(form(type), stack, data);
                }
            }
        };
    }

    /** Forge 1.4.7: the handler of a sheet and sub id ({@code ForgeHooksClient.bindTexture(sheet, id)}); see {@code ForgeHooksClient.mcc$renderContext}. */
    public static void registerRenderContextHandler(String texture, int subId, legacyconnector.v1_6_4.net.minecraftforge.client.IRenderContextHandler handler) {
        legacyconnector.v1_7_10.net.minecraftforge.client.ForgeHooksClient.mcc$renderContext(texture, subId,
                handler == null ? null : handler::beforeRenderContext, handler == null ? null : handler::afterRenderContext);
    }
}
