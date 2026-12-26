package legacyconnector.v1_6_4.facade.net.minecraftforge.client;

/** Facade of the 1.7.10 shim's {@code ForgeHooksClient} for 1.4.7 and 1.5.2 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class ForgeHooksClient {
    private ForgeHooksClient() {}

    /**
     * Forge 1.4.7 {@code beforeBlockRender(block, renderer)}: bound the texture file the block named ({@code getTextureFile()}) before a custom renderer drew it.
     * The renderer usually has bound {@code /terrain.png} itself, and a tile index is read in the image bound when a face is drawn: without the block's own file
     * a block held by an entity showed the vanilla tile of its index (a basalt with tile 17 of its mod's sheet was drawn as bedrock, #310).
     */
    public static void beforeBlockRender(legacyconnector.v1_7_10.net.minecraft.block.Block block,
            legacyconnector.v1_7_10.net.minecraft.client.renderer.RenderBlocks renderer) {
        String file = mcc$ownFile(block, renderer);
        if (file != null) legacyconnector.v1_7_10.net.minecraftforge.client.ForgeHooksClient.bindTexture(file, 0);
    }

    /** Forge 1.4.7 {@code afterBlockRender(block, renderer)}: bound the default terrain file again; see {@link #beforeBlockRender}. */
    public static void afterBlockRender(legacyconnector.v1_7_10.net.minecraft.block.Block block,
            legacyconnector.v1_7_10.net.minecraft.client.renderer.RenderBlocks renderer) {
        if (mcc$ownFile(block, renderer) != null) legacyconnector.v1_7_10.net.minecraftforge.client.ForgeHooksClient.unbindTexture();
    }

    /** The file to bind for a block, null when it draws from the default one or the renderer draws a fixed tile (a digging crack). */
    public static String mcc$ownFile(legacyconnector.v1_7_10.net.minecraft.block.Block block,
            legacyconnector.v1_7_10.net.minecraft.client.renderer.RenderBlocks renderer) {
        if (block == null || renderer != null && renderer.hasOverrideBlockTexture()) return null;
        String file = block.getTextureFile();
        return file == null || org.kylebeep.legacyconnector.v1_6_4.bridge.Textures152.isVanillaSheet(file) ? null : file;
    }

    /** Forge 1.4.7 {@code getArmorTexture(armor, default)}: the item's own armor texture path when it names one (a {@code getArmorTextureFile} provider), else the default. */
    public static String getArmorTexture(legacyconnector.v1_7_10.net.minecraft.item.ItemStack armor, String defaultTexture) {
        String own = armor == null ? null : legacyconnector.v1_6_4.net.minecraftforge.common.IArmorTextureProvider.mcc$textureOf(armor.getItem(), armor);
        return own != null ? own : defaultTexture;
    }

    /**
     * Forge 1.5.2 {@code getArmorTexture(entity, armor, default, slot, layer)}: the item's own armor texture ({@code Item.getArmorTexture}; layer 0 is the armor, 1 its
     * overlay) when it names one, else the default path.
     */
    public static String getArmorTexture(legacyconnector.v1_7_10.net.minecraft.entity.Entity entity, legacyconnector.v1_7_10.net.minecraft.item.ItemStack armor,
            String defaultTexture, int slot, int layer) {
        if (armor == null || armor.getItem() == null) return defaultTexture;
        String own = armor.getItem().getArmorTexture(armor, entity, slot, layer == 1 ? "overlay" : null);
        return own != null ? own : defaultTexture;
    }

    /** Forge 1.6.4 {@code getArmorTexture(entity, armor, default, slot, layer, type)}: the layer was not used any more, the type ("overlay" or null) names it. */
    public static String getArmorTexture(legacyconnector.v1_7_10.net.minecraft.entity.Entity entity, legacyconnector.v1_7_10.net.minecraft.item.ItemStack armor,
            String defaultTexture, int slot, int layer, String type) {
        return legacyconnector.v1_7_10.net.minecraftforge.client.ForgeHooksClient.getArmorTexture(entity, armor, defaultTexture, slot, type);
    }

    /** Forge 1.4.7 and 1.5.2 {@code renderEquippedItem(renderer, blocks, entity, stack)}: a held item, always of the type {@code EQUIPPED} (1.6 added the first person type). */
    public static void renderEquippedItem(legacyconnector.v1_7_10.net.minecraftforge.client.IItemRenderer customRenderer,
            legacyconnector.v1_7_10.net.minecraft.client.renderer.RenderBlocks renderBlocks, legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase entity,
            legacyconnector.v1_7_10.net.minecraft.item.ItemStack item) {
        legacyconnector.v1_7_10.net.minecraftforge.client.ForgeHooksClient.renderEquippedItem(
                legacyconnector.v1_7_10.net.minecraftforge.client.IItemRenderer.ItemRenderType.EQUIPPED, customRenderer, renderBlocks, entity, item);
    }
}
