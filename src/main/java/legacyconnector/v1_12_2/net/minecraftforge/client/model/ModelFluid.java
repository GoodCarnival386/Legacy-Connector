package legacyconnector.v1_12_2.net.minecraftforge.client.model;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import java.util.Collection;
import java.util.function.Function;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.IBakedModel;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ItemOverrideList;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.SimpleBakedModel;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureAtlasSprite;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.VertexFormat;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.common.model.IModelState;
import legacyconnector.v1_12_2.net.minecraftforge.common.model.TRSRTransformation;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.Fluid;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidRegistry;

/**
 * Forge's fluid block model ({@code forge:fluid}). The fluid's surface, flow and level are drawn by the modern fluid renderer from the
 * bridged fluid's textures, so the model of a block state carries no quads: only the still texture as its particle (breaking and landing
 * particles). Without a state it is Forge's item form: one flat quad of the still texture in the fluid's colour, on the south side.
 */
public final class ModelFluid implements IModel {
    public static final ModelFluid WATER = new ModelFluid(FluidRegistry.WATER);
    public static final ModelFluid LAVA = new ModelFluid(FluidRegistry.LAVA);

    private final Fluid fluid;

    public ModelFluid(Fluid fluid) {
        this.fluid = fluid;
    }

    @Override
    public Collection<ResourceLocation> getTextures() {
        if (fluid == null) return ImmutableList.of();
        ImmutableList.Builder<ResourceLocation> builder = ImmutableList.builder();
        if (fluid.getStill() != null) builder.add(fluid.getStill());
        if (fluid.getFlowing() != null) builder.add(fluid.getFlowing());
        return builder.build();
    }

    @Override
    public IBakedModel bake(IModelState state, VertexFormat format, Function<ResourceLocation, TextureAtlasSprite> bakedTextureGetter) {
        return mcc$bake(state, format, bakedTextureGetter, 0);
    }

    /** @param tint the tint index of the item's quad, 0 in Forge; -1 where the layer's own colour of the item must not be laid over the fluid's */
    public IBakedModel mcc$bake(IModelState state, VertexFormat format, Function<ResourceLocation, TextureAtlasSprite> bakedTextureGetter, int tint) {
        TextureAtlasSprite still = fluid != null && fluid.getStill() != null ? bakedTextureGetter.apply(fluid.getStill()) : null;
        if (still == null) still = bakedTextureGetter.apply(new ResourceLocation("missingno"));
        java.util.Map<EnumFacing, java.util.List<legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.BakedQuad>> faces = new java.util.EnumMap<>(EnumFacing.class);
        var item = ImmutableList.of(itemQuad(format, state == null ? java.util.Optional.empty() : state.apply(java.util.Optional.empty()), still, tint));
        var views = state == null ? ImmutableMap.<ItemCameraTransforms.TransformType, TRSRTransformation>of() : PerspectiveMapWrapper.getTransforms(state);
        return new SimpleBakedModel(ImmutableList.of(), faces, true, false, still, ItemCameraTransforms.DEFAULT, ItemOverrideList.NONE) {
            @Override
            public java.util.List<legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.BakedQuad> getQuads(
                    legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState block, EnumFacing side, long rand) {
                return block == null && side == EnumFacing.SOUTH ? item : ImmutableList.of();
            }

            @Override
            public org.apache.commons.lang3.tuple.Pair<? extends IBakedModel, javax.vecmath.Matrix4f> handlePerspective(ItemCameraTransforms.TransformType view) {
                return PerspectiveMapWrapper.handlePerspective(this, views, view);
            }
        };
    }

    /** BakedFluid.buildQuads without a state: x and u from {0, 1, 1, 0}, y and v from {0, 0, 1, 1}, z 0, turned up. */
    private legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.BakedQuad itemQuad(VertexFormat format, java.util.Optional<TRSRTransformation> transform,
            TextureAtlasSprite still, int tint) {
        int color = fluid == null ? 0xFFFFFFFF : fluid.getColor();
        var builder = new legacyconnector.v1_12_2.net.minecraftforge.client.model.pipeline.UnpackedBakedQuad.Builder(format);
        builder.setQuadOrientation(EnumFacing.UP);
        builder.setTexture(still);
        builder.setQuadTint(tint);
        for (int i = 0; i < 4; i++) {
            float x = i == 1 || i == 2 ? 1 : 0, y = i > 1 ? 1 : 0;
            var pos = new javax.vecmath.Vector4f(x, y, 0, 1);
            if (transform.isPresent() && !transform.get().isIdentity()) transform.get().transformPosition(pos);
            var elements = format.getElements();
            for (int e = 0; e < elements.size(); e++) {
                switch (elements.get(e).getUsage()) {
                    case POSITION -> builder.put(e, pos.x, pos.y, pos.z, 1);
                    case COLOR -> builder.put(e, (color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, (color >>> 24) / 255F);
                    case UV -> {
                        if (elements.get(e).getIndex() == 0) builder.put(e, still.getInterpolatedU(x * 16), still.getInterpolatedV(y * 16), 0, 1);
                        else builder.put(e);
                    }
                    case NORMAL -> builder.put(e, 0, 1, 0, 0);
                    default -> builder.put(e);
                }
            }
        }
        return builder.build();
    }

    @Override
    public IModelState getDefaultState() {
        return TRSRTransformation.identity();
    }

    /** {@code "fluid"} from the blockstate's custom data picks the fluid. */
    @Override
    public ModelFluid process(ImmutableMap<String, String> customData) {
        if (!customData.containsKey("fluid")) return this;
        Fluid f = FluidRegistry.getFluid(customData.get("fluid").replace("\"", ""));
        return f == null ? this : new ModelFluid(f);
    }
}
