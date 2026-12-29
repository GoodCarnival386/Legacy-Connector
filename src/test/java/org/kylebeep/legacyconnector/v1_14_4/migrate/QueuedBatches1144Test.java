package org.kylebeep.legacyconnector.v1_14_4.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix4f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_16_5.migrate.Render1165;

/**
 * What the game put into its shared buffers before a 1.14.4 renderer draws belongs to the matrix, the fog and the colour the game had then. The renderer's own
 * matrix moved it: beds and villagers were gone from the picture as soon as a totem's beam was drawn after them.
 */
class QueuedBatches1144Test {
    /** Something waits in it, as far as anyone can tell: a source of another class than the game's. */
    private static final class Source extends MultiBufferSource.BufferSource {
        Source() {
            super(new ByteBufferBuilder(256), new LinkedHashMap<>());
        }
    }

    private final List<Matrix4f> drawnIn = new ArrayList<>();
    private final List<Float> drawnWith = new ArrayList<>();
    private final MultiBufferSource.BufferSource buffers = new Source();
    private GameState1144 game, before;

    private Object thread;

    private static java.lang.reflect.Field renderThread() throws ReflectiveOperationException {
        var field = RenderSystem.class.getDeclaredField("renderThread");
        field.setAccessible(true);
        return field;
    }

    @BeforeEach
    void theMatrixOfAMod() throws ReflectiveOperationException {
        thread = renderThread().get(null);
        renderThread().set(null, Thread.currentThread());
        before = GameState1144.now();
        RenderSystem.getModelViewStack().pushMatrix().rotateY(0.5F);
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setShaderFogStart(40.0F);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        game = GameState1144.now();
        RenderSystem.getModelViewStack().translate(3.0F, 1.0F, -16.0F);
        RenderSystem.applyModelViewMatrix();
    }

    @AfterEach
    void restore() throws ReflectiveOperationException {
        RenderSystem.getModelViewStack().popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setShaderFogStart(before.fogStart());
        RenderSystem.setShaderColor(before.color()[0], before.color()[1], before.color()[2], before.color()[3]);
        renderThread().set(null, thread);
    }

    private void flush(MultiBufferSource.BufferSource source) {
        drawnIn.add(new Matrix4f(RenderSystem.getModelViewMatrix()));
        drawnWith.add(RenderSystem.getShaderFogStart());
        drawnWith.add(RenderSystem.getShaderColor()[1]);
    }

    @Test
    void whatWaitedIsDrawnInTheGamesMatrixAndTheModKeepsItsOwn() {
        Matrix4f mod = new Matrix4f(RenderSystem.getModelViewMatrix());
        Render1144.drawQueued(buffers, game, this::flush);
        assertEquals(List.of(game.modelView()), drawnIn);
        assertEquals(mod, new Matrix4f(RenderSystem.getModelViewMatrix()));
        assertEquals(mod, new Matrix4f(RenderSystem.getModelViewStack()));
    }

    @Test
    void whatWaitedKeepsItsFogAndColour() {
        Render1165.noFog();
        RenderSystem.setShaderColor(0.5F, 0.0F, 0.5F, 1.0F);
        Render1144.drawQueued(buffers, game, this::flush);
        assertEquals(List.of(40.0F, 1.0F), drawnWith);
        assertEquals(Float.MAX_VALUE, RenderSystem.getShaderFogStart(), "the mod's own drawing goes on without fog");
        assertEquals(0.0F, RenderSystem.getShaderColor()[1]);
        Render1165.enableFog();
    }

    @Test
    void nothingIsDrawnEarlyWithoutNeed() {
        Render1144.drawQueued(buffers, null, this::flush);
        Render1144.drawQueued(buffers, GameState1144.now(), this::flush);
        assertEquals(List.of(), drawnIn, "the state is not known, or it is the same: the flush after the drawing does it");
    }
}
