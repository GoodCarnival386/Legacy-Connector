package org.kylepitcock.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Proxy;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.BakedQuad;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.IBakedModel;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ItemOverrideList;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureAtlasSprite;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.IFlexibleBakedModel;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.ISmartBlockModel;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.ISmartItemModel;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Baked models of the 1.8 shape (face quads, general quads, a smart model per stack or state) answer 1.9's questions. */
class BakedModel18Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static BakedQuad quad() {
        return new BakedQuad(new int[28], -1, EnumFacing.UP, null);
    }

    /** What every model of both versions has. */
    private abstract static class Base implements IBakedModel {
        @Override public boolean isAmbientOcclusion() { return false; }
        @Override public boolean isGui3d() { return false; }
        @Override public boolean isBuiltInRenderer() { return false; }
        @Override public TextureAtlasSprite getParticleTexture() { return null; }
    }

    private static class Old extends Base {
        final List<BakedQuad> up = List.of(quad()), general = List.of(quad(), quad());
        @Override public List<BakedQuad> getFaceQuads(EnumFacing side) { return side == EnumFacing.UP ? up : List.of(); }
        @Override public List<BakedQuad> getGeneralQuads() { return general; }
    }

    private static final class SmartItem extends Old implements ISmartItemModel {
        final Old chosen = new Old();
        @Override public IBakedModel handleItemState(ItemStack stack) { return chosen; }
    }

    private static final class SmartBlock extends Old implements ISmartBlockModel {
        final Old chosen = new Old();
        @Override public IBakedModel handleBlockState(IBlockState state) { return chosen; }
    }

    @Test void theOldQuadsAnswerTheNewQuestion() {
        Old m = new Old();
        assertSame(m.up, m.getQuads(null, EnumFacing.UP, 0));
        assertEquals(0, m.getQuads(null, EnumFacing.DOWN, 0).size());
        assertSame(m.general, m.getQuads(null, null, 0));
        assertSame(ItemOverrideList.NONE, m.getOverrides());
        var wrapped = new IFlexibleBakedModel.Wrapper(m, null);
        assertSame(m.general, wrapped.getQuads(null, null, 0));
    }

    @Test void aNewModelAnswersTheOldQuestions() {
        List<BakedQuad> up = List.of(quad()), general = List.of();
        IBakedModel m = new Base() {
            @Override public List<BakedQuad> getQuads(IBlockState state, EnumFacing side, long rand) { return side == null ? general : up; }
            @Override public ItemOverrideList getOverrides() { return ItemOverrideList.NONE; }
        };
        assertSame(up, m.getFaceQuads(EnumFacing.UP));
        assertSame(general, m.getGeneralQuads());
    }

    @Test void aSmartItemModelPicksTheModelOfTheStack() {
        SmartItem m = new SmartItem();
        assertSame(m.chosen, m.getOverrides().handleItemState(m, ItemStack.EMPTY, null, null));
    }

    @Test void aSmartBlockModelPicksTheModelOfTheState() {
        SmartBlock m = new SmartBlock();
        IBlockState state = (IBlockState) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {IBlockState.class}, (p, method, args) -> null);
        assertSame(m.chosen.up, m.getQuads(state, EnumFacing.UP, 0));
        assertSame(m.general, m.getQuads(null, null, 0));
    }
}
