package org.kylepitcock.legacyconnector.client;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntBinaryOperator;
import java.util.function.Predicate;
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
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.kylepitcock.legacyconnector.core.LegacyModRecord;
import org.kylepitcock.legacyconnector.core.LegacyMods;
import org.kylepitcock.legacyconnector.util.LegacyCallers;
import org.kylepitcock.legacyconnector.v1_12_2.adapter.Legacy1122Block;
import org.kylepitcock.legacyconnector.v1_12_2.client.HalfCutOutBlocks1122;
import org.kylepitcock.legacyconnector.v1_7_10.adapter.LegacyBlockAdapter;

/**
 * Faint texels of cut out blocks. From 1.7 to 1.16 the game discarded a cut out block's texels up to half opacity; since 1.17 only the mipped cutout
 * layer does, and the plain one keeps everything above a tenth. A window of white stained glass (opacity 0.4) in a cut out block was a hole with a few
 * specks and became a white plate. The models of those versions' blocks that show such a texel get the old limit on those faces.
 */
public final class FaintCutout {
    /** The plain cutout layer discards up to this alpha, the old game up to {@link #HALF}. */
    private static final int KEPT = 25;
    private static final int HALF = 127;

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
        Map<TextureAtlasSprite, Boolean> sprites = new ConcurrentHashMap<>(); // asked again while chunks are meshed
        Predicate<BakedQuad> faint = quad -> quad.getSprite() != null && sprites.computeIfAbsent(quad.getSprite(),
                s -> faint(s.contents().width(), s.contents().height(), (x, y) -> s.getPixelRGBA(0, x, y)));
        Map<BakedModel, BakedModel> done = new IdentityHashMap<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (!halfAlpha(block)) continue;
            // a block of an in-place version is given its layer by its mod's client setup, which may still be to come
            boolean layerKnown = block instanceof Legacy1122Block || block instanceof LegacyBlockAdapter;
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                ModelResourceLocation key = BlockModelShaper.stateToModelLocation(state);
                BakedModel model = models.get(key);
                // raised twice, a face would fall under the limit with all its texels
                if (model == null || model instanceof HalfAlpha || HalfCutOutBlocks1122.raises(model)) continue;
                BakedModel now = done.get(model);
                if (now == null) {
                    now = shows(model, state, layerKnown, faint) ? new HalfAlpha(model, faint) : model;
                    done.put(model, now);
                }
                if (now != model) models.put(key, now);
            }
        }
    }

    private static boolean shows(BakedModel model, BlockState state, boolean layerKnown, Predicate<BakedQuad> faint) {
        try {
            RandomSource random = RandomSource.create(42);
            if (layerKnown && !model.getRenderTypes(state, random, ModelData.EMPTY).contains(RenderType.cutout())) return false;
            for (int i = -1; i < 6; i++) {
                random.setSeed(42);
                for (BakedQuad quad : model.getQuads(state, i < 0 ? null : Direction.from3DDataValue(i), random, ModelData.EMPTY, null)) {
                    if (faint.test(quad)) return true;
                }
            }
        } catch (RuntimeException | LinkageError e) {
            // a model that needs a world to answer: drawn as it is
        }
        return false;
    }

    /** Whether any texel is one the old limit discarded and the plain cutout layer keeps. {@code pixels}: x, y to a colour with its alpha in the top byte. */
    static boolean faint(int width, int height, IntBinaryOperator pixels) {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int alpha = pixels.applyAsInt(x, y) >>> 24;
                if (alpha > KEPT && alpha <= HALF) return true;
            }
        }
        return false;
    }

    /**
     * The model, the faces with faint texels raised to the old limit in the plain cutout layer (see {@link HalfCutOutBlocks1122}). Not drawn in the mipped
     * layer instead: that one cuts at a tenth too with Sodium.
     */
    static final class HalfAlpha extends BakedModelWrapper<BakedModel> {
        private final Predicate<BakedQuad> faint;

        HalfAlpha(BakedModel model, Predicate<BakedQuad> faint) {
            super(model);
            this.faint = faint;
        }

        @Override
        public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType type) {
            return HalfCutOutBlocks1122.raised(super.getQuads(state, side, random, data, type), type, faint);
        }
    }
}
