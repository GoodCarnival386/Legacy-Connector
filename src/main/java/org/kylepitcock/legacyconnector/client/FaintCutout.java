package org.kylepitcock.legacyconnector.client;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import java.util.function.IntBinaryOperator;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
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
 * specks and became a white plate. The faces of those versions' blocks that show such a texel get a vertex alpha of 0.2: the game compares texel times
 * vertex, so a tenth falls on the old limit, and the layer does not blend, so nothing else shows it. The mipped layer is no way out: with Sodium it
 * discards up to a tenth as well. A face with that vertex alpha must never be drawn in it: without Sodium, and for falling and pushed blocks also with it,
 * the mipped layer discards up to a half, which is every texel of such a face. So with Sodium the faint faces of a block of the mipped layer move to
 * the plain one.
 *
 * <p>Models the layer or the game made are wrapped when they are baked. A model a mod wrote in code keeps its class, which its mod looks for, and is asked
 * where its faces pass through the layer: {@code Models1122.ModernView} (1.8 to 1.12.2) and {@code Render1182.getQuads} (1.13.2 to 1.16.5).</p>
 */
public final class FaintCutout {
    /** The plain cutout layer discards up to this alpha, the old game up to {@link #HALF}. */
    private static final int KEPT = 25;
    private static final int HALF = 127;
    /** 0.1 / 0.5, as a vertex colour's alpha. */
    private static final int VERTEX = 51;

    private FaintCutout() {}

    public static void register(IEventBus modBus) {
        // last: the models as the mods left them
        modBus.addListener(EventPriority.LOWEST, (ModelEvent.ModifyBakingResult event) -> wrap(event.getModels()));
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

    private static void wrap(Map<ModelResourceLocation, BakedModel> models) {
        if (LegacyMods.isEmpty()) return;
        Map<TextureAtlasSprite, Boolean> sprites = new ConcurrentHashMap<>(); // the meshing threads ask it too
        baked = sprites;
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
                    now = shows(model, state, layerKnown, sprites) ? new HalfAlpha(model, quad -> faint(quad, sprites)) : model;
                    done.put(model, now);
                }
                if (now != model) models.put(key, now);
            }
        }
    }

    static boolean shows(BakedModel model, BlockState state, boolean layerKnown, Map<TextureAtlasSprite, Boolean> sprites) {
        try {
            RandomSource random = RandomSource.create(42);
            if (layerKnown && !cutOut(model.getRenderTypes(state, random, ModelData.EMPTY), mippedMoves())) return false;
            if (model instanceof IsbrhBlockModel) return true; // its renderer picks the icons while a chunk is meshed: each face is asked then
            for (int i = -1; i < 6; i++) {
                random.setSeed(42);
                for (BakedQuad quad : model.getQuads(state, i < 0 ? null : Direction.from3DDataValue(i), random, ModelData.EMPTY, null)) {
                    if (faint(quad, sprites)) return true;
                }
            }
        } catch (RuntimeException | LinkageError e) {
            // a model that needs a world to answer: drawn as it is
        }
        return false;
    }

    /** Whether a block of these layers can have faces the old limit cut: the plain cutout layer, and with Sodium the mipped one. */
    static boolean cutOut(ChunkRenderTypeSet types, boolean mippedMoves) {
        return types.contains(RenderType.cutout()) || mippedMoves && types.contains(RenderType.cutoutMipped());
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

    /** The sprites of the last bake, for the models written in code. */
    private static volatile Map<TextureAtlasSprite, Boolean> baked = new ConcurrentHashMap<>();

    /** Whether the terrain's mipped layer has the plain one's limit. */
    private static boolean mippedMoves() {
        return org.kylepitcock.legacyconnector.compat.SodiumSecondView.renders();
    }

    /** The layers of a model: with Sodium the plain cutout layer too for one that has only the mipped one. */
    static ChunkRenderTypeSet layers(ChunkRenderTypeSet types, boolean mippedMoves) {
        return mippedMoves && moves(types) ? ChunkRenderTypeSet.union(types, ChunkRenderTypeSet.of(RenderType.cutout())) : types;
    }

    /** A model that draws in both cutout layers keeps its faces where they are: asking it for both at once would use up its random numbers. */
    private static boolean moves(ChunkRenderTypeSet types) {
        return types.contains(RenderType.cutoutMipped()) && !types.contains(RenderType.cutout());
    }

    /**
     * The faces of one layer. {@code ask}: the model's own faces of a layer; {@code own}: its own layers (asked only when {@code mippedMoves}).
     */
    static List<BakedQuad> faces(RenderType type, Function<RenderType, List<BakedQuad>> ask, Supplier<ChunkRenderTypeSet> own, boolean mippedMoves,
            Predicate<BakedQuad> faint) {
        if (mippedMoves && (type == RenderType.cutout() || type == RenderType.cutoutMipped()) && moves(own.get())) {
            boolean plain = type == RenderType.cutout();
            List<BakedQuad> out = new ArrayList<>();
            for (BakedQuad quad : ask.apply(RenderType.cutoutMipped())) if (faint.test(quad) == plain) out.add(plain ? raised(quad) : quad);
            return out;
        }
        List<BakedQuad> quads = ask.apply(type);
        return type == RenderType.cutout() ? cut(quads, faint) : quads;
    }

    private static List<BakedQuad> cut(List<BakedQuad> quads, Predicate<BakedQuad> faint) {
        List<BakedQuad> out = null;
        for (int i = 0; i < quads.size(); i++) {
            BakedQuad quad = quads.get(i);
            if (!faint.test(quad)) continue;
            BakedQuad raised = raised(quad);
            if (raised == quad) continue;
            if (out == null) out = new ArrayList<>(quads);
            out.set(i, raised);
        }
        return out == null ? quads : out;
    }

    /** By model class, asked for every face list of a chunk: whether its mod's version had the old limit. */
    private static final ClassValue<Boolean> OLD_LIMIT = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            return halfAlpha(LegacyCallers.sourceVersion(type));
        }
    };

    /** One layer's faces of a 1.13.2 to 1.18.2 model written in code. */
    public static List<BakedQuad> ofModel(Object model, List<BakedQuad> quads, RenderType type) {
        if (type != RenderType.cutout() || quads == null || quads.isEmpty() || !OLD_LIMIT.get(model.getClass())) return quads;
        return cut(quads, FaintCutout::faintNow);
    }

    /** One layer's faces of a 1.8 to 1.12.2 model written in code. {@code own}: the layers of its block. */
    public static List<BakedQuad> ofLegacyModel(RenderType type, Function<RenderType, List<BakedQuad>> ask, Supplier<ChunkRenderTypeSet> own) {
        boolean moved = MOVED.get();
        if (type == RenderType.cutoutMipped() && !moved && mippedMoves()) {
            List<BakedQuad> quads = ask.apply(type);
            for (BakedQuad quad : quads) {
                if (faintNow(quad)) {
                    moveFromNowOn();
                    break;
                }
            }
            return quads;
        }
        return faces(type, ask, own, moved, FaintCutout::faintNow);
    }

    /** The layers of a 1.8 to 1.12.2 model written in code; see {@link #MOVED}. */
    public static ChunkRenderTypeSet layersOfLegacyModel(ChunkRenderTypeSet types) {
        return layers(types, MOVED.get());
    }

    /**
     * A model written in code shows only while a chunk is meshed whether it has faint faces, after it was asked for its layers. Asking every such model of
     * the mipped layer for a second layer would double its work for nothing in most packs. So that begins with the first faint face one shows (with Sodium),
     * and the chunks are meshed once more.
     */
    private static final AtomicBoolean MOVED = new AtomicBoolean();

    private static void moveFromNowOn() {
        if (!MOVED.compareAndSet(false, true)) return;
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (mc.level != null) mc.levelRenderer.allChanged();
        });
    }

    private static boolean faintNow(BakedQuad quad) {
        return faint(quad, baked);
    }

    /** The face with {@link #VERTEX} at each corner (times the alpha it has). One that is so faint already was raised before, or never drawn: itself. */
    static BakedQuad raised(BakedQuad quad) {
        int[] data = quad.getVertices();
        int most = 0;
        for (int i = 0; i < 4; i++) most = Math.max(most, data[i * 8 + 3] >>> 24);
        if (most <= VERTEX) return quad;
        data = data.clone();
        for (int i = 0; i < 4; i++) {
            int colour = data[i * 8 + 3];
            data[i * 8 + 3] = (colour >>> 24) * VERTEX / 255 << 24 | colour & 0xFFFFFF;
        }
        return new BakedQuad(data, quad.getTintIndex(), quad.getDirection(), quad.getSprite(), quad.isShade(), quad.hasAmbientOcclusion());
    }

    /** The model with the old limit on its cut out faces. */
    static final class HalfAlpha extends BakedModelWrapper<BakedModel> {
        private final Predicate<BakedQuad> faint;

        HalfAlpha(BakedModel model, Predicate<BakedQuad> faint) {
            super(model);
            this.faint = faint;
        }

        @Override
        public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType type) {
            return faces(type, t -> super.getQuads(state, side, random, data, t), () -> super.getRenderTypes(state, RandomSource.create(42), data), mippedMoves(), faint);
        }

        @Override
        public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
            return layers(super.getRenderTypes(state, random, data), mippedMoves());
        }
    }
}
