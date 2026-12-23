package org.kylepitcock.legacyconnector.client;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.IntBinaryOperator;
import java.util.function.UnaryOperator;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.kylepitcock.legacyconnector.core.LegacyModRecord;
import org.kylepitcock.legacyconnector.core.LegacyMods;
import org.kylepitcock.legacyconnector.util.LegacyCallers;
import org.kylepitcock.legacyconnector.v1_12_2.adapter.Legacy1122Block;
import org.kylepitcock.legacyconnector.v1_12_2.client.Models1122;
import org.kylepitcock.legacyconnector.v1_7_10.adapter.LegacyBlockAdapter;
import org.kylepitcock.legacyconnector.v1_7_10.client.IsbrhBlockModel;

/**
 * Faint texels of cut out blocks. From 1.7 to 1.16 the game discarded a cut out block's texels up to half opacity; since 1.17 only the mipped cutout
 * layer does, and the plain one keeps everything above a tenth. A window of white stained glass (opacity 0.4) in a cut out block was a hole with a few
 * specks and became a white plate. The faces of those versions' blocks that show such a texel get a copy of the sprite in which it is empty
 * ({@link HoledSprites}). A face without a copy (a sprite made in code, or one that shows several sprites) gets a vertex alpha of 0.2: the game compares
 * texel times vertex, so a tenth falls on the old limit, but shader packs do not look at it. The mipped layer is no way out: with Sodium it discards up
 * to a tenth as well.
 */
public final class FaintCutout {
    /** The plain cutout layer discards up to this alpha, the old game up to {@link #HALF}. */
    private static final int KEPT = 25;
    static final int HALF = 127;
    /** 0.1 / 0.5, as a vertex colour's alpha. */
    private static final int VERTEX = 51;

    private FaintCutout() {}

    public static void register(IEventBus modBus) {
        // last: the models as the mods left them
        modBus.addListener(EventPriority.LOWEST, (ModelEvent.ModifyBakingResult event) -> wrap(event.getModels(), event.getTextureGetter()));
    }

    /** Whether the version of a translated jar discarded cut out texels up to half opacity (1.6.4 and older: up to a tenth, as the game does now). */
    static boolean halfAlpha(String version) {
        return version.equals("1.7.2") || version.equals("1.7.10") || version.matches("1\\.(8|9|1[0-6])(\\..*)?");
    }

    private static boolean halfAlpha(Block block) {
        if (block instanceof Legacy1122Block) return true;
        if (block instanceof LegacyBlockAdapter) {
            LegacyModRecord mod = LegacyMods.find(BuiltInRegistries.BLOCK.getKey(block).getNamespace());
            return mod != null && halfAlpha(mod.version);
        }
        return halfAlpha(LegacyCallers.sourceVersion(block.getClass()));
    }

    private static void wrap(Map<ModelResourceLocation, BakedModel> models, Function<Material, TextureAtlasSprite> atlas) {
        if (LegacyMods.isEmpty()) return;
        Map<TextureAtlasSprite, Boolean> sprites = new ConcurrentHashMap<>(); // the meshing threads ask it too
        Map<ResourceLocation, HoledSprites.Pair> copies = HoledSprites.pairs(atlas);
        UnaryOperator<BakedQuad> holes = quad -> withHoles(quad, copies, sprites);
        Map<BakedModel, BakedModel> done = new IdentityHashMap<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (!halfAlpha(block)) continue;
            // a block of an in-place version is given its layer by its mod's client setup, which may still be to come
            boolean layerKnown = block instanceof Legacy1122Block || block instanceof LegacyBlockAdapter;
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                ModelResourceLocation key = BlockModelShaper.stateToModelLocation(state);
                BakedModel model = models.get(key);
                // a model a mod wrote in code is found by its class again (Models1122.legacy)
                if (model == null || model instanceof HalfAlpha || model instanceof Models1122.ModernView) continue;
                BakedModel now = done.get(model);
                if (now == null) {
                    now = shows(model, state, layerKnown, holes) ? new HalfAlpha(model, holes) : model;
                    done.put(model, now);
                }
                if (now != model) models.put(key, now);
            }
        }
    }

    static boolean shows(BakedModel model, BlockState state, boolean layerKnown, UnaryOperator<BakedQuad> holes) {
        try {
            RandomSource random = RandomSource.create(42);
            if (layerKnown && !model.getRenderTypes(state, random, ModelData.EMPTY).contains(RenderType.cutout())) return false;
            if (model instanceof IsbrhBlockModel) return true; // its renderer picks the icons while a chunk is meshed: each face is asked then
            for (int i = -1; i < 6; i++) {
                random.setSeed(42);
                for (BakedQuad quad : model.getQuads(state, i < 0 ? null : Direction.from3DDataValue(i), random, ModelData.EMPTY, null)) {
                    if (holes.apply(quad) != quad) return true;
                }
            }
        } catch (RuntimeException | LinkageError e) {
            // a model that needs a world to answer: drawn as it is
        }
        return false;
    }

    /** The face as the old limit left it: itself, when it shows no faint texel. */
    private static BakedQuad withHoles(BakedQuad quad, Map<ResourceLocation, HoledSprites.Pair> copies, Map<TextureAtlasSprite, Boolean> sprites) {
        TextureAtlasSprite sprite = quad.getSprite();
        if (sprite == null) return quad;
        HoledSprites.Pair pair = TextureAtlas.LOCATION_BLOCKS.equals(sprite.atlasLocation()) ? copies.get(sprite.contents().name()) : null;
        BakedQuad swapped = pair == null ? null : pair.swap(quad);
        if (swapped != null) return swapped;
        return faint(quad, sprites) ? raised(quad) : quad;
    }

    private static boolean faint(BakedQuad quad, Map<TextureAtlasSprite, Boolean> sprites) {
        TextureAtlasSprite sprite = quad.getSprite();
        return sprite != null && sprites.computeIfAbsent(sprite, FaintCutout::faint);
    }

    private static boolean faint(TextureAtlasSprite s) {
        try {
            return faint(s.contents().width(), s.contents().height(), (x, y) -> s.getPixelRGBA(0, x, y));
        } catch (RuntimeException e) {
            return false; // pixels that cannot be read: drawn as they are (this is also asked while chunks are meshed)
        }
    }

    /** Whether any texel is discarded by the old limit only. {@code pixels}: x, y to a colour with its alpha in the top byte. */
    static boolean faint(int width, int height, IntBinaryOperator pixels) {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int alpha = pixels.applyAsInt(x, y) >>> 24;
                if (alpha > KEPT && alpha <= HALF) return true;
            }
        }
        return false;
    }

    /** The face with {@link #VERTEX} at each corner (times the alpha it has). */
    static BakedQuad raised(BakedQuad quad) {
        int[] data = quad.getVertices().clone();
        for (int i = 0; i < 4; i++) {
            int colour = data[i * 8 + 3];
            data[i * 8 + 3] = (colour >>> 24) * VERTEX / 255 << 24 | colour & 0xFFFFFF;
        }
        return new BakedQuad(data, quad.getTintIndex(), quad.getDirection(), quad.getSprite(), quad.isShade(), quad.hasAmbientOcclusion());
    }

    /** The model with the old limit on the faces of its plain cutout layer. */
    static final class HalfAlpha extends BakedModelWrapper<BakedModel> {
        private final UnaryOperator<BakedQuad> holes;

        HalfAlpha(BakedModel model, UnaryOperator<BakedQuad> holes) {
            super(model);
            this.holes = holes;
        }

        @Override
        public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType type) {
            List<BakedQuad> quads = super.getQuads(state, side, random, data, type);
            if (type != RenderType.cutout() || quads.isEmpty()) return quads;
            List<BakedQuad> out = null;
            for (int i = 0; i < quads.size(); i++) {
                BakedQuad quad = quads.get(i), now = holes.apply(quad);
                if (now == quad) continue;
                if (out == null) out = new ArrayList<>(quads);
                out.set(i, now);
            }
            return out == null ? quads : out;
        }
    }
}
