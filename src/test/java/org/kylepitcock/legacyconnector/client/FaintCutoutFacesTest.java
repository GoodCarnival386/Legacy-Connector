package org.kylepitcock.legacyconnector.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Which cut-out faces need the higher alpha limit of 1.7 to 1.16, and that the modern limit then falls on it. */
class FaintCutoutFacesTest {
    @BeforeAll
    static void bootstrap() throws ReflectiveOperationException {
        var dist = FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, Dist.CLIENT);
        LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void texelsBetweenTheTwoLimits() {
        assertTrue(FaintCutout.faint(2, 1, (x, y) -> x == 0 ? 0x66FFFFFF : 0xA3FFFFFF), "white stained glass: 0.4, its edge 0.64");
        assertFalse(FaintCutout.faint(2, 1, (x, y) -> x == 0 ? 0 : 0xFFFFFFFF), "bars: clear or opaque");
        assertFalse(FaintCutout.faint(2, 1, (x, y) -> x == 0 ? 0x19FFFFFF : 0x80FFFFFF), "dropped by both, drawn by both");
        assertTrue(FaintCutout.faint(1, 1, (x, y) -> 0x1AFFFFFF));
        assertTrue(FaintCutout.faint(1, 1, (x, y) -> 0x7FFFFFFF));
    }

    private static BakedQuad quad(int colour) {
        int[] data = new int[32];
        for (int i = 0; i < 4; i++) data[i * 8 + 3] = colour;
        return new BakedQuad(data, 7, Direction.WEST, null, true);
    }

    private static final BakedQuad FRAME = quad(-1), GLASS = quad(0xFF336699);

    private static ChunkRenderTypeSet cutout() {
        return ChunkRenderTypeSet.of(RenderType.cutout());
    }

    private static BakedModel model() {
        BakedModel base = (BakedModel) Proxy.newProxyInstance(BakedModel.class.getClassLoader(), new Class<?>[] {BakedModel.class},
                (self, method, args) -> method.getName().equals("getQuads") ? List.of(FRAME, GLASS) : method.getName().equals("getRenderTypes") ? cutout() : null);
        return new FaintCutout.HalfAlpha(base, quad -> quad == GLASS);
    }

    private static List<BakedQuad> quads(RenderType type) {
        return model().getQuads(null, null, RandomSource.create(1), ModelData.EMPTY, type);
    }

    /** The mipped layer discards below a half: a face with the lowered vertex alpha would be gone there, its opaque texels too. */
    @Test
    void theLayerStaysTheSame() {
        assertEquals(List.of(RenderType.cutout()), model().getRenderTypes(null, RandomSource.create(1), ModelData.EMPTY).asList());
        assertEquals(List.of(FRAME, GLASS), quads(RenderType.cutoutMipped()));
    }

    @Test
    void theModernLimitFallsOnTheOldOne() {
        int alpha = FaintCutout.raised(FRAME).getVertices()[3] >>> 24;
        assertTrue(127 / 255F * (alpha / 255F) < 0.1F, "0.5 was dropped");
        assertTrue(128 / 255F * (alpha / 255F) >= 0.1F, "and what is above it drawn");
    }

    @Test
    void onlyTheGlassOfTheCutOutTypeChanges() {
        var cutOut = quads(RenderType.cutout());
        assertSame(FRAME, cutOut.get(0));
        BakedQuad glass = cutOut.get(1);
        for (int i = 0; i < 4; i++) assertEquals(0x33336699, glass.getVertices()[i * 8 + 3]);
        assertEquals(7, glass.getTintIndex());
        assertEquals(Direction.WEST, glass.getDirection());
        assertEquals(0xFF336699, GLASS.getVertices()[3], "the model's own face is not written to");
        assertEquals(List.of(FRAME, GLASS), quads(RenderType.solid()));
        assertEquals(List.of(FRAME, GLASS), quads(null), "breaking particles and overlays");
    }
}
