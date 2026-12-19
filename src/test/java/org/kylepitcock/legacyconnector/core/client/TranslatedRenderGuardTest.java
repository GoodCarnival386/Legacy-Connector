package org.kylepitcock.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import org.junit.jupiter.api.Test;

/** A translated block entity renderer that throws is left out and its pushed poses are popped; other renderers fail as before (pack client run 39). */
class TranslatedRenderGuardTest {
    static final class Translated {}
    static final class Native {}

    @Test
    void aTranslatedRendererThatThrowsIsLeftOutAndThePoseStackStaysBalanced() {
        PoseStack pose = new PoseStack();
        PoseStack.Pose top = pose.last();
        int[] calls = {0};
        Runnable draw = () -> {
            calls[0]++;
            pose.pushPose();
            pose.pushPose();
            throw new ClassCastException("buffer extension missing");
        };
        TranslatedRenderGuard.render(new Translated(), pose, draw, c -> true);
        assertSame(top, pose.last(), "the poses the renderer pushed are popped");
        assertTrue(pose.clear());
        assertTrue(TranslatedRenderGuard.failed(Translated.class));
        TranslatedRenderGuard.render(new Translated(), pose, draw, c -> true);
        assertEquals(1, calls[0], "a failed renderer is not called again");
    }

    @Test
    void anotherRendererStillFailsAsBefore() {
        PoseStack pose = new PoseStack();
        assertThrows(IllegalStateException.class,
                () -> TranslatedRenderGuard.render(new Native(), pose, () -> { throw new IllegalStateException("vanilla bug"); }, c -> false));
        assertFalse(TranslatedRenderGuard.failed(Native.class));
    }
}
