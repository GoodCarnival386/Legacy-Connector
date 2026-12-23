package org.kylepitcock.legacyconnector.v1_12_2.client;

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
import net.neoforged.neoforge.client.model.data.ModelData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Which cut-out faces need the higher alpha limit of 1.12.2, and that the modern limit then falls on it. */
class HalfCutOutBlocks1122Test {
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
        assertTrue(HalfCutOutBlocks1122.halfDropped(2, 1, (x, y) -> x == 0 ? 0x66FFFFFF : 0xA3FFFFFF), "white stained glass: 0.4, its edge 0.64");
        assertFalse(HalfCutOutBlocks1122.halfDropped(2, 1, (x, y) -> x == 0 ? 0 : 0xFFFFFFFF), "bars: clear or opaque");
        assertFalse(HalfCutOutBlocks1122.halfDropped(2, 1, (x, y) -> x == 0 ? 0x19FFFFFF : 0x80FFFFFF), "dropped by both, drawn by both");
        assertTrue(HalfCutOutBlocks1122.halfDropped(1, 1, (x, y) -> 0x1AFFFFFF));
        assertTrue(HalfCutOutBlocks1122.halfDropped(1, 1, (x, y) -> 0x7FFFFFFF));
    }

    private static BakedQuad quad(int colour) {
        int[] data = new int[32];
        for (int i = 0; i < 4; i++) data[i * 8 + 3] = colour;
        return new BakedQuad(data, 7, Direction.WEST, null, true);
    }

    private static final BakedQuad FRAME = quad(-1), GLASS = quad(0xFF336699);

    private static List<BakedQuad> quads(RenderType type) {
        BakedModel base = (BakedModel) Proxy.newProxyInstance(BakedModel.class.getClassLoader(), new Class<?>[] {BakedModel.class},
                (self, method, args) -> method.getName().equals("getQuads") ? List.of(FRAME, GLASS) : null);
        return new HalfCutOutBlocks1122.View(base, quad -> quad == GLASS).getQuads(null, null, RandomSource.create(1), ModelData.EMPTY, type);
    }

    @Test
    void theModernLimitFallsOnTheOldOne() {
        int alpha = HalfCutOutBlocks1122.raised(FRAME).getVertices()[3] >>> 24;
        assertTrue(127 / 255F * (alpha / 255F) < 0.1F, "0.5 was dropped");
        assertTrue(128 / 255F * (alpha / 255F) >= 0.1F, "and what is above it drawn");
    }

    /** Two listeners look for such faces; raised by both, a face would lose its opaque texels as well. */
    @Test
    void aModelThatHasTheLimitSaysSo() {
        BakedModel base = (BakedModel) Proxy.newProxyInstance(BakedModel.class.getClassLoader(), new Class<?>[] {BakedModel.class}, (self, method, args) -> null);
        assertFalse(HalfCutOutBlocks1122.raises(base));
        assertTrue(HalfCutOutBlocks1122.raises(new HalfCutOutBlocks1122.View(base, quad -> true)));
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
