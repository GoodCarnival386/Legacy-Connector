package legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model;

import java.util.List;
import javax.vecmath.Matrix4f;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureAtlasSprite;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.ISmartBlockModel;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.ISmartItemModel;
import org.apache.commons.lang3.tuple.Pair;

/**
 * A baked model. Models the game made are seen through {@link org.kylepitcock.legacyconnector.v1_12_2.client.Models1122} (their quads
 * converted to the legacy layout); a mod's own implementation that replaces a model in ModelBakeEvent is drawn through a modern model
 * that asks it for quads.
 */
public interface IBakedModel {
    /** 1.9 merged {@link #getFaceQuads}, {@link #getGeneralQuads} and {@link ISmartBlockModel} into this method; a 1.8 model only has those. */
    default List<BakedQuad> getQuads(IBlockState state, EnumFacing side, long rand) {
        IBakedModel model = this;
        if (state != null && this instanceof ISmartBlockModel smart) {
            IBakedModel chosen = smart.handleBlockState(state);
            if (chosen != null) model = chosen;
        }
        return side == null ? model.getGeneralQuads() : model.getFaceQuads(side);
    }

    /** 1.8: the quads culled with the given side. A 1.8 model implements it, one of a later version answers from {@link #getQuads}. */
    default List<BakedQuad> getFaceQuads(EnumFacing side) {
        return getQuads(null, side, 0L);
    }

    /** 1.8: the quads that are never culled. */
    default List<BakedQuad> getGeneralQuads() {
        return getQuads(null, null, 0L);
    }

    /** Forge 1.8 ({@code IFlexibleBakedModel}): the vertex format of the model's quads. */
    default legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.VertexFormat getFormat() {
        return legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.DefaultVertexFormats.ITEM;
    }

    boolean isAmbientOcclusion();

    boolean isGui3d();

    boolean isBuiltInRenderer();

    TextureAtlasSprite getParticleTexture();

    @Deprecated
    default ItemCameraTransforms getItemCameraTransforms() {
        return ItemCameraTransforms.DEFAULT;
    }

    /** 1.9's overrides took the place of Forge 1.8's {@link ISmartItemModel}, a model that picks one per stack itself. */
    default ItemOverrideList getOverrides() {
        return this instanceof ISmartItemModel ? ItemOverrideList.mcc$SMART : ItemOverrideList.NONE;
    }

    default boolean isAmbientOcclusion(IBlockState state) {
        return isAmbientOcclusion();
    }

    /** The model to draw for a display type and the matrix to apply (null: none), from the deprecated camera transforms by default. */
    default Pair<? extends IBakedModel, Matrix4f> handlePerspective(ItemCameraTransforms.TransformType cameraTransformType) {
        return legacyconnector.v1_12_2.net.minecraftforge.client.ForgeHooksClient.handlePerspective(this, cameraTransformType);
    }
}
