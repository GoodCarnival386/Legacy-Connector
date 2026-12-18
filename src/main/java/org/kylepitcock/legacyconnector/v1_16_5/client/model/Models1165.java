package org.kylepitcock.legacyconnector.v1_16_5.client.model;

import com.google.common.collect.ImmutableList;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Transformation;
import java.util.List;
import java.util.function.Function;
import legacyconnector.v1_20_1.net.minecraftforge.client.model.ForgeModelBakery;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElement;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.SimpleModelState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelDataManager;
import net.neoforged.neoforge.client.model.geometry.UnbakedGeometryHelper;

/** Forge 36 model helpers NeoForge removed or reshaped (forward stage A1, {@code forward/1.16.5/mc-calls.tsv}). */
public final class Models1165 {
    private Models1165() {}

    /**
     * {@code ItemLayerModel.getQuadsForSprite(tint, sprite, transform)}: the quads of a flat item layer (front, back and the pixel edges) with the layer's
     * tint index, as NeoForge's item layer model builds them.
     */
    public static ImmutableList<BakedQuad> getQuadsForSprite(int tint, TextureAtlasSprite sprite, Transformation transform) {
        List<BlockElement> elements = UnbakedGeometryHelper.createUnbakedItemElements(tint, sprite);
        List<BakedQuad> quads = UnbakedGeometryHelper.bakeElements(elements, material -> sprite,
                new SimpleModelState(transform == null ? Transformation.identity() : transform));
        return ImmutableList.copyOf(quads);
    }

    /** Forge 36's static {@code ModelDataManager.getModelData(level, pos)}: the client level's model data at the position (empty when none). */
    public static ModelData getModelData(Level level, BlockPos pos) {
        if (level == null) return ModelData.EMPTY;
        ModelDataManager manager = level.getModelDataManager();
        ModelData data = manager == null ? null : manager.getAt(pos);
        return data == null ? ModelData.EMPTY : data;
    }

    /**
     * Forge 36's {@code ForgeHooksClient.drawItemLayered}: each render pass of the model with each of its render types (an
     * {@link ItemMultiLayerBakedModel1165} answers one pass per layer).
     */
    public static void drawItemLayered(ItemRenderer renderer, BakedModel model, ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light, int overlay,
            boolean fabulous) {
        for (BakedModel pass : model.getRenderPasses(stack, fabulous)) {
            for (RenderType type : pass.getRenderTypes(stack, fabulous)) {
                VertexConsumer consumer = fabulous ? ItemRenderer.getFoilBufferDirect(buffers, type, true, stack.hasFoil())
                        : ItemRenderer.getFoilBuffer(buffers, type, true, stack.hasFoil());
                renderer.renderModelLists(pass, stack, light, overlay, pose, consumer);
            }
        }
    }

    /**
     * {@code ModelBakeEvent.getModelLoader()}: the game's bakery of this bake. Forge 36's {@code ModelLoader} is a {@code ModelBakery} and mods hand
     * it on as one (a model's constructor taking a {@code ModelBakery}), so stage A1 renames the class to the host {@link ModelBakery} and its
     * Forge members to the helpers below.
     */
    public static ModelBakery getModelLoader(ModelEvent.ModifyBakingResult event) {
        return event.getModelBakery();
    }

    /** Forge 36 {@code ModelBakeEvent.getModelManager()} (the event is NeoForge's {@code ModifyBakingResult}, which has none): the game's model manager. */
    public static net.minecraft.client.resources.model.ModelManager getModelManager(ModelEvent.ModifyBakingResult event) {
        return net.minecraft.client.Minecraft.getInstance().getModelManager();
    }

    /** Forge 36 {@code ModelLoader.instance()}: the bakery of the last model load (null before the first). */
    public static ModelBakery modelLoaderInstance() {
        return ForgeModelBakery.instance().bakery();
    }

    /** Forge 36 {@code ModelLoader.getModelOrMissing(location)}. */
    public static net.minecraft.client.resources.model.UnbakedModel getModelOrMissing(ModelBakery bakery, ResourceLocation location) {
        return ForgeModelBakery.of(bakery).getModelOrMissing(location);
    }

    /** Forge 36 {@code ModelLoader.getSpecialModels()}: the models mods asked for with {@code addSpecialModel}. */
    public static java.util.Set<ResourceLocation> getSpecialModels(ModelBakery bakery) {
        return ForgeModelBakery.getSpecialModels();
    }

    /** Forge 36 {@code ModelLoader.addSpecialModel(location)}. */
    public static void addSpecialModel(ResourceLocation location) {
        ForgeModelBakery.addSpecialModel(location);
    }

    /** Forge 36 {@code ModelLoader.defaultTextureGetter()}. */
    public static Function<Material, TextureAtlasSprite> defaultTextureGetter() {
        return ForgeModelBakery.defaultTextureGetter();
    }

    /** Forge 36 {@code ModelLoader.defaultModelGetter()}. */
    public static Function<ResourceLocation, net.minecraft.client.resources.model.UnbakedModel> defaultModelGetter() {
        return ForgeModelBakery.defaultModelGetter();
    }

    /** Forge 36 {@code ModelLoader.getInventoryVariant(name)}. */
    public static org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyModelResourceLocation getInventoryVariant(String name) {
        return ForgeModelBakery.getInventoryVariant(name);
    }

    /** {@code IModelTransform.getPartTransformation(part)} on any model state (Forge 36 default: identity). */
    public static Transformation getPartTransformation(ModelState state, Object part) {
        return PartTransforms1165.of(state, part);
    }

    /** Forge 36's {@code ModelBakery.getBakedModel(location, state, sprites)}: the bake of the model through the bakery (or the bake in progress). */
    public static BakedModel getBakedModel(ModelBakery bakery, ResourceLocation location, ModelState state, Function<Material, TextureAtlasSprite> sprites) {
        return ForgeModelBakery.of(bakery).getBakedModel(location, state, sprites);
    }
}
