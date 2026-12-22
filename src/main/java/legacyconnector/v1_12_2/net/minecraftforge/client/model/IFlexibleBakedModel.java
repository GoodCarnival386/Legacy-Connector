package legacyconnector.v1_12_2.net.minecraftforge.client.model;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.BakedQuad;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.IBakedModel;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureAtlasSprite;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.VertexFormat;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;

/**
 * Forge 1.8 (gone in 1.9): a baked model that names its vertex format. A 1.8 jar's own references are renamed to {@link IBakedModel}, which has
 * {@code getFormat}, so that the return types of 1.8 and 1.12 methods agree; this name only holds the wrapper class.
 */
public interface IFlexibleBakedModel extends IBakedModel {
    /** A baked model seen with a vertex format. */
    class Wrapper implements IFlexibleBakedModel {
        private final IBakedModel parent;
        private final VertexFormat format;

        public Wrapper(IBakedModel parent, VertexFormat format) {
            this.parent = parent;
            this.format = format;
        }

        @Override
        public List<BakedQuad> getFaceQuads(EnumFacing side) {
            return parent.getFaceQuads(side);
        }

        @Override
        public List<BakedQuad> getGeneralQuads() {
            return parent.getGeneralQuads();
        }

        @Override
        public boolean isAmbientOcclusion() {
            return parent.isAmbientOcclusion();
        }

        @Override
        public boolean isGui3d() {
            return parent.isGui3d();
        }

        @Override
        public boolean isBuiltInRenderer() {
            return parent.isBuiltInRenderer();
        }

        @Override
        public TextureAtlasSprite getParticleTexture() {
            return parent.getParticleTexture();
        }

        @Override
        @SuppressWarnings("deprecation")
        public ItemCameraTransforms getItemCameraTransforms() {
            return parent.getItemCameraTransforms();
        }

        @Override
        public VertexFormat getFormat() {
            return format;
        }
    }
}
