package legacyconnector.v1_12_2.net.minecraftforge.client.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.BakedQuad;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.IBakedModel;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureAtlasSprite;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraftforge.common.model.IModelPart;
import legacyconnector.v1_12_2.net.minecraftforge.common.model.IModelState;
import legacyconnector.v1_12_2.net.minecraftforge.common.model.TRSRTransformation;
import org.junit.jupiter.api.Test;

/** Models written against 1.8 to 1.11.2 Forge, asked through 1.12's methods, and the other way round. */
class Models18Test {
    /** The members both forms share. */
    private abstract static class Base implements IBakedModel {
        @Override public boolean isAmbientOcclusion() { return false; }
        @Override public boolean isGui3d() { return false; }
        @Override public boolean isBuiltInRenderer() { return false; }
        @Override public TextureAtlasSprite getParticleTexture() { return null; }
    }

    private static final List<BakedQuad> GENERAL = new java.util.ArrayList<>(), FACE = new java.util.LinkedList<>();

    private static class Old extends Base {
        @Override public List<BakedQuad> getFaceQuads(EnumFacing side) { return FACE; }
        @Override public List<BakedQuad> getGeneralQuads() { return GENERAL; }
    }

    private static final class OldSmart extends Base implements ISmartBlockModel, ISmartItemModel {
        final IBakedModel answer = new Old();
        @Override public List<BakedQuad> getFaceQuads(EnumFacing side) { return List.of(); }
        @Override public List<BakedQuad> getGeneralQuads() { return List.of(); }
        @Override public IBakedModel handleBlockState(IBlockState state) { return answer; }
        @Override public IBakedModel handleItemState(legacyconnector.v1_12_2.net.minecraft.item.ItemStack stack) { return answer; }
    }

    private static final class New extends Base {
        @Override public List<BakedQuad> getQuads(IBlockState state, EnumFacing side, long rand) { return side == null ? GENERAL : FACE; }
    }

    private static IBlockState state() {
        return (IBlockState) java.lang.reflect.Proxy.newProxyInstance(Models18Test.class.getClassLoader(), new Class<?>[] {IBlockState.class}, (p, m, a) -> null);
    }

    @Test void anOldModelAnswersGetQuads() {
        assertSame(GENERAL, new Old().getQuads(null, null, 0));
        assertSame(FACE, new Old().getQuads(null, EnumFacing.UP, 0));
    }

    @Test void aNewModelAnswersTheOldMethods() {
        assertSame(GENERAL, new New().getGeneralQuads());
        assertSame(FACE, new New().getFaceQuads(EnumFacing.UP));
    }

    @Test void aSmartModelChoosesByStateAndStack() {
        OldSmart smart = new OldSmart();
        assertSame(GENERAL, smart.getQuads(state(), null, 0));
        assertTrue(smart.getQuads(null, null, 0).isEmpty());
        assertSame(smart.answer, smart.getOverrides().handleItemState(smart, null, null, null));
        assertSame(legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ItemOverrideList.NONE, new Old().getOverrides());
    }

    @Test void aGuavaModelStateAnswersJavaOptional() {
        IModelState old = new IModelState() {
            @Override public com.google.common.base.Optional<TRSRTransformation> apply(com.google.common.base.Optional<? extends IModelPart> part) {
                return part.isPresent() ? com.google.common.base.Optional.absent() : com.google.common.base.Optional.of(TRSRTransformation.identity());
            }
        };
        assertTrue(old.apply(Optional.empty()).isPresent());
        assertTrue(TRSRTransformation.identity().apply(com.google.common.base.Optional.absent()).isPresent());
    }

    @Test void aGuavaBakeIsReached() {
        IBakedModel baked = new Old();
        IModel old = new IModel() {
            @Override public IBakedModel bake(IModelState state, legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.VertexFormat format,
                    com.google.common.base.Function<legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation, TextureAtlasSprite> getter) {
                return baked;
            }
        };
        java.util.function.Function<legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation, TextureAtlasSprite> getter = r -> null;
        assertSame(baked, old.bake(TRSRTransformation.identity(), null, getter));
    }
}
