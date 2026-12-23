package org.kylepitcock.legacyconnector.v1_12_2.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntBinaryOperator;
import java.util.function.Predicate;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.util.BlockRenderLayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.kylepitcock.legacyconnector.v1_12_2.adapter.Legacy1122Block;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.Registries1122;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.SubtypeBlocks1122;

/**
 * The alpha cut-off of the cut-out layer. Up to 1.12.2 the world's terrain was drawn with alphaFunc(GREATER, 0.5) in both cut-out layers; the modern
 * {@code cutout} type drops what is below 0.1. A pane of stained glass (alpha 0.4) in a cut-out block was a hole with a frame and became a solid sheet.
 *
 * <p>The faces whose texture has texels between the two limits get a vertex alpha of 0.2: the cut-off looks at texel times vertex, so 0.1 falls on
 * the old limit, and the layer does not blend, so nothing else shows it. The {@code cutout_mipped} type is no way out: it cuts at 0.5 in the game, but
 * at 0.1 with Sodium. Models a mod wrote in code are left alone.</p>
 */
public final class HalfCutOutBlocks1122 {
    /** The highest alpha the modern cut-out type drops, and the highest the legacy one dropped. */
    private static final int DROPPED_NOW = 25, DROPPED_THEN = 127;

    private HalfCutOutBlocks1122() {}

    static void wrap(Map<ModelResourceLocation, BakedModel> models) {
        Map<TextureAtlasSprite, Boolean> sprites = new ConcurrentHashMap<>();
        Predicate<BakedQuad> half = quad -> quad.getSprite() != null && sprites.computeIfAbsent(quad.getSprite(),
                s -> halfDropped(s.contents().width(), s.contents().height(), (x, y) -> s.getPixelRGBA(0, x, y)));
        for (Block block : Registries1122.BLOCKS.getValues()) {
            if (!(block.mcc$modern instanceof Legacy1122Block modern)) continue;
            try {
                boolean[] cutOut = new boolean[16];
                for (IBlockState state : block.getBlockState().getValidStates()) {
                    if (cutOutOnly(block, state)) cutOut[block.getMetaFromState(state) & 15] = true;
                }
                for (int meta = 0; meta < 16; meta++) {
                    if (!cutOut[meta]) continue;
                    BlockState state = SubtypeBlocks1122.canonical(modern.stateForMeta(meta));
                    ModelResourceLocation location = BlockModelShaper.stateToModelLocation(state);
                    BakedModel model = models.get(location);
                    if (model == null || model instanceof Models1122.ModernView || model instanceof CustomRenderTypeModels1122.View || model instanceof View) continue;
                    if (shows(model, state, half)) models.put(location, new View(model, half));
                }
            } catch (RuntimeException | LinkageError e) {
                RenderErrors1122.report("looking for half see-through texels in the cut-out block " + block.getRegistryName(), e);
            }
        }
    }

    /** A block that is also drawn in the solid or the translucent layer showed these texels there. */
    private static boolean cutOutOnly(Block block, IBlockState state) {
        return block.canRenderInLayer(state, BlockRenderLayer.CUTOUT) && !block.canRenderInLayer(state, BlockRenderLayer.SOLID)
                && !block.canRenderInLayer(state, BlockRenderLayer.TRANSLUCENT);
    }

    private static boolean shows(BakedModel model, BlockState state, Predicate<BakedQuad> half) {
        RandomSource random = RandomSource.create(42);
        for (int i = -1; i < 6; i++) {
            random.setSeed(42);
            for (BakedQuad quad : model.getQuads(state, i < 0 ? null : Direction.from3DDataValue(i), random, ModelData.EMPTY, null)) {
                if (half.test(quad)) return true;
            }
        }
        return false;
    }

    /** Whether a texel the legacy cut-out dropped is one the modern one draws. {@code pixels}: x, y to a colour with its alpha in the top byte. */
    static boolean halfDropped(int width, int height, IntBinaryOperator pixels) {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int alpha = pixels.applyAsInt(x, y) >>> 24;
                if (alpha > DROPPED_NOW && alpha <= DROPPED_THEN) return true;
            }
        }
        return false;
    }

    /** 0.1 / 0.5, as a vertex colour's alpha. */
    private static final int ALPHA = 51;

    /** The face with {@link #ALPHA} at each corner (times the alpha it has). */
    static BakedQuad raised(BakedQuad quad) {
        int[] data = quad.getVertices().clone();
        for (int i = 0; i < 4; i++) {
            int colour = data[i * 8 + 3];
            data[i * 8 + 3] = (colour >>> 24) * ALPHA / 255 << 24 | colour & 0xFFFFFF;
        }
        return new BakedQuad(data, quad.getTintIndex(), quad.getDirection(), quad.getSprite(), quad.isShade(), quad.hasAmbientOcclusion());
    }

    /** Whether the model already has the old limit on its faces. */
    public static boolean raises(BakedModel model) {
        return model instanceof View;
    }

    /** The faces as the layer {@code type} draws them: those of {@code half} raised in the plain cut-out layer, all others as they are. */
    public static List<BakedQuad> raised(List<BakedQuad> quads, RenderType type, Predicate<BakedQuad> half) {
        if (type != RenderType.cutout() || quads.isEmpty()) return quads;
        List<BakedQuad> out = new ArrayList<>(quads.size());
        for (BakedQuad quad : quads) out.add(half.test(quad) ? raised(quad) : quad);
        return out;
    }

    /** The model with the old limit on its cut-out faces. */
    static final class View extends BakedModelWrapper<BakedModel> {
        private final Predicate<BakedQuad> half;

        View(BakedModel model, Predicate<BakedQuad> half) {
            super(model);
            this.half = half;
        }

        @Override
        public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand, ModelData data, RenderType type) {
            return raised(super.getQuads(state, side, rand, data, type), type, half);
        }
    }
}
