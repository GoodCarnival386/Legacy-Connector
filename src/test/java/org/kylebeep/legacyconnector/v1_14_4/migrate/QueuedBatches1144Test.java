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

/**
 * What the game put into its shared buffers before a 1.14.4 renderer draws belongs to the matrix the game had then. The renderer's own matrix moved it: beds and
 * villagers were gone from the picture as soon as a totem's beam was drawn after them.
 */
class QueuedBatches1144Test {
    /** Something waits in it, as far as anyone can tell: a source of another class than the game's. */
    private static final class Source extends MultiBufferSource.BufferSource {
        Source() {
            super(new ByteBufferBuilder(256), new LinkedHashMap<>());
        }
    }

    private final List<Matrix4f> drawnIn = new ArrayList<>();
    private final MultiBufferSource.BufferSource buffers = new Source();
    private final Matrix4f game = new Matrix4f().rotateY(0.5F);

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
        RenderSystem.getModelViewStack().pushMatrix().set(game).translate(3.0F, 1.0F, -16.0F);
        RenderSystem.applyModelViewMatrix();
    }

    @AfterEach
    void restore() throws ReflectiveOperationException {
        RenderSystem.getModelViewStack().popMatrix();
        RenderSystem.applyModelViewMatrix();
        renderThread().set(null, thread);
    }

    private void flush(MultiBufferSource.BufferSource source) {
        drawnIn.add(new Matrix4f(RenderSystem.getModelViewMatrix()));
    }

    @Test
    void whatWaitedIsDrawnInTheGamesMatrixAndTheModKeepsItsOwn() {
        Matrix4f mod = new Matrix4f(RenderSystem.getModelViewMatrix());
        Render1144.drawQueued(buffers, game, this::flush);
        assertEquals(List.of(game), drawnIn);
        assertEquals(mod, new Matrix4f(RenderSystem.getModelViewMatrix()));
        assertEquals(mod, new Matrix4f(RenderSystem.getModelViewStack()));
    }

    @Test
    void nothingIsDrawnEarlyWithoutNeed() {
        Render1144.drawQueued(buffers, null, this::flush);
        Render1144.drawQueued(buffers, new Matrix4f(RenderSystem.getModelViewMatrix()), this::flush);
        assertEquals(List.of(), drawnIn, "the matrix is not known, or it is the same: the flush after the drawing does it");
    }
}
