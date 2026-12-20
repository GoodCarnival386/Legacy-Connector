package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import com.mojang.blaze3d.vertex.VertexBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.BoatModel;
import net.minecraft.client.model.ChestBoatModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.ResourceLocation;

/**
 * Rendering API of Minecraft 1.19.2 that 1.19.3 to 1.20 changed, on the 1.21.1 host ({@code forward/1.19.2/mc-calls.tsv}, stage 3).
 */
public final class Render1192 {
    private Render1192() {}

    /** {@code RenderSystem.enableTexture()} / {@code disableTexture()} and {@code GlStateManager._enableTexture()} / {@code _disableTexture()}: 1.19.4 removed the
     * fixed-function texture switch; the shader decides whether it samples a texture, so there is nothing to do. */
    public static void noTextureSwitch() {}

    /**
     * {@code RenderSystem.setProjectionMatrix(matrix)}: 1.19.4 added how translucent geometry is sorted under it. Vanilla passes
     * {@code ORTHOGRAPHIC_Z} with its orthographic projections (screens, maps, item icons) and {@code DISTANCE_TO_ORIGIN} with the perspective one of the
     * world; the matrix tells which it is (an orthographic projection keeps w = 1: its last row is 0 0 0 1).
     */
    public static void setProjectionMatrix(org.joml.Matrix4f matrix) {
        com.mojang.blaze3d.systems.RenderSystem.setProjectionMatrix(matrix, sortingFor(matrix));
    }

    static com.mojang.blaze3d.vertex.VertexSorting sortingFor(org.joml.Matrix4f m) {
        boolean orthographic = m.m03() == 0.0F && m.m13() == 0.0F && m.m23() == 0.0F && m.m33() == 1.0F;
        return orthographic ? com.mojang.blaze3d.vertex.VertexSorting.ORTHOGRAPHIC_Z : com.mojang.blaze3d.vertex.VertexSorting.DISTANCE_TO_ORIGIN;
    }

    // ------------------------------------------------------------------ TextureAtlasSprite (1.19.3 moved the image data to SpriteContents)

    public static ResourceLocation getName(TextureAtlasSprite sprite) {
        return sprite.contents().name();
    }

    public static int getWidth(TextureAtlasSprite sprite) {
        return sprite.contents().width();
    }

    public static int getHeight(TextureAtlasSprite sprite) {
        return sprite.contents().height();
    }

    public static int getFrameCount(TextureAtlasSprite sprite) {
        return (int) sprite.contents().getUniqueFrames().count();
    }

    /**
     * {@code TextureAtlasSprite.atlas()}: the atlas the sprite was stitched into. The model manager holds only the model atlases (blocks, signs,
     * banners, ...); the mob effect, painting and GUI atlases live in their own holders, and every atlas is registered with the texture manager by its
     * location. The model manager threw for those (a mob effect icon drawn by an effect list in JEI).
     */
    public static TextureAtlas atlas(TextureAtlasSprite sprite) {
        return atlasOf(Minecraft.getInstance(), sprite.atlasLocation());
    }

    /**
     * The atlas stitched under {@code location}. {@code ModelManager.getAtlas} only knows the model atlases and throws (NPE) for the others (mob effects,
     * paintings, map decorations, GUI sprites, particles: each its own {@code TextureAtlasHolder}), so those come from the texture manager, where every
     * atlas registers itself. Total: an unknown location answers the block atlas (never null, never throws).
     */
    public static TextureAtlas atlasOf(Minecraft mc, ResourceLocation location) {
        try {
            if (location != null) {
                net.minecraft.client.renderer.texture.AbstractTexture t = mc.getTextureManager().getTexture(location, null);
                if (t instanceof TextureAtlas a) return a;
                try {
                    return mc.getModelManager().getAtlas(location);
                } catch (RuntimeException ignored) {
                    // not a model atlas
                }
            }
        } catch (RuntimeException ignored) {
            // fall through
        }
        return mc.getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS);
    }

    /** {@code TextureAtlasSprite.close()}: the atlas owns the contents now and closes them itself. */
    public static void close(TextureAtlasSprite sprite) {}

    // ------------------------------------------------------------------ NativeImage colour helpers (1.20 moved them to FastColor.ABGR32)

    public static int getA(int abgr) {
        return abgr >> 24 & 255;
    }

    public static int getR(int abgr) {
        return abgr & 255;
    }

    public static int getG(int abgr) {
        return abgr >> 8 & 255;
    }

    public static int getB(int abgr) {
        return abgr >> 16 & 255;
    }

    /** {@code NativeImage.combine(alpha, blue, green, red)}. */
    public static int combine(int alpha, int blue, int green, int red) {
        return (alpha & 255) << 24 | (blue & 255) << 16 | (green & 255) << 8 | red & 255;
    }

    // ------------------------------------------------------------------ constructors that gained a parameter

    /** {@code new VertexBuffer()}: 1.20 asks for the usage; 1.19.2's buffers were uploaded once and drawn often. */
    public static VertexBuffer vertexBuffer() {
        return new VertexBuffer(VertexBuffer.Usage.STATIC);
    }

    /** {@code new HumanoidArmorLayer(parent, inner, outer)}: 1.20 also takes the model manager (armor trims). */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static HumanoidArmorLayer armorLayer(RenderLayerParent parent, HumanoidModel inner, HumanoidModel outer) {
        return new HumanoidArmorLayer(parent, inner, outer, Minecraft.getInstance().getModelManager());
    }

    /** {@code =args} token of {@code super(parent, inner, outer)} in a 1.19.2 {@code HumanoidArmorLayer} subclass: the model manager. */
    @SuppressWarnings("rawtypes")
    public static ModelManager modelManager(RenderLayerParent parent) {
        return Minecraft.getInstance().getModelManager();
    }

    /**
     * {@code new BoatModel(root, hasChest)}: 1.19.3 made the chest boat its own model class. A root without the boat's parts (a mod looping over every
     * {@code Boat.Type} bakes the raft layer of the bamboo type 1.20 added) gets a boat built from vanilla's boat layer, so it still renders, with that
     * type's texture; before, its renderer failed and the whole client resource reload with it (pack client run 25).
     */
    public static BoatModel boatModel(ModelPart root, boolean chest) {
        // --- ATM8 client gaps
        if (root == null || !root.hasChild("water_patch")) root = boatBodyModel(chest).bakeRoot();
        // --- END ATM8 client gaps
        return chest ? new ChestBoatModel(root) : new BoatModel(root);
    }

    /** {@code BoatModel.createBodyModel(hasChest)}. */
    public static LayerDefinition boatBodyModel(boolean chest) {
        return chest ? ChestBoatModel.createBodyModel() : BoatModel.createBodyModel();
    }

    // ------------------------------------------------------------------ bridge tokens

    /** Item renderers screens set as their own ({@code Screen.itemRenderer = ...}, 1.16-1.19), by screen. */
    private static final java.util.Map<Object, net.minecraft.client.renderer.entity.ItemRenderer> SCREEN_ITEM_RENDERERS =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /**
     * {@code Screen.itemRenderer} (gone in 1.20: items are drawn through the graphics) and the bridge token for {@code ClientTooltipComponent.renderImage}:
     * the renderer the screen set as its own, else the game's.
     */
    public static net.minecraft.client.renderer.entity.ItemRenderer itemRenderer(Object self) {
        net.minecraft.client.renderer.entity.ItemRenderer own = self == null ? null : SCREEN_ITEM_RENDERERS.get(self);
        return own != null ? own : Minecraft.getInstance().getItemRenderer();
    }

    /** A screen's write of {@code itemRenderer}: its own reads answer it (the game's slot drawing goes through the graphics). */
    public static void setItemRenderer(Object self, net.minecraft.client.renderer.entity.ItemRenderer renderer) {
        if (renderer == null) SCREEN_ITEM_RENDERERS.remove(self);
        else SCREEN_ITEM_RENDERERS.put(self, renderer);
    }

    /** Bridge token for the blit offset parameter 1.20 dropped (the pose's z translation carries it now). */
    public static int zero(Object self) {
        return 0;
    }
}
