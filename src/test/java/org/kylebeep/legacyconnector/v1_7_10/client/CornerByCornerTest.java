package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** Both layers of a legacy model reach the buffer by the game's way, whatever a renderer mod can do with the buffer. */
class CornerByCornerTest {
    /** As Sodium's VertexBufferWriter: a box is written another way into a buffer that has it. */
    private interface Writer {}

    private static class Plain implements VertexConsumer {
        final List<String> got = new ArrayList<>();

        private VertexConsumer note(String what) {
            got.add(what);
            return this;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            return note("at " + x + " " + y + " " + z);
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            return note("colour " + r + " " + g + " " + b + " " + a);
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return note("uv " + u + " " + v);
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return note("overlay " + u + " " + v);
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return note("light " + u + " " + v);
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return note("normal " + x + " " + y + " " + z);
        }
    }

    private static class Writing extends Plain implements Writer {}

    /** The interface may come from a class above. */
    private static final class WritingToo extends Writing {}

    @Test
    void aBufferWithAWayOfItsOwnIsHidden() {
        assertFalse(CornerByCorner.of(new Writing()) instanceof Writer);
        assertFalse(CornerByCorner.of(new WritingToo()) instanceof Writer);
    }

    @Test
    void theGamesAndOurBuffersStayAsTheyAre() {
        var plain = new Plain();
        assertSame(plain, CornerByCorner.of(plain));
        var tint = new LitTint.Consumer(plain, new Vector3f[] {new Vector3f(0, 1, 0), new Vector3f(0, 1, 0)});
        assertSame(tint, CornerByCorner.of(tint));
        try (var bytes = new ByteBufferBuilder(256)) {
            var game = new BufferBuilder(bytes, VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
            assertSame(game, CornerByCorner.of(game));
        }
    }

    @Test
    void everythingArrives() {
        var plain = new Plain();
        var hidden = new Writing();
        for (VertexConsumer to : List.of(plain, CornerByCorner.of(hidden))) {
            to.addVertex(1, 2, 3, 0x80402010, 0.25F, 0.5F, 0x30004, 0xF000A0, 0, 1, 0);
            to.addVertex(4, 5, 6).setColor(1, 2, 3, 4).setUv(0.1F, 0.2F).setUv1(5, 6).setUv2(7, 8).setNormal(1, 0, 0);
        }
        assertEquals(12, plain.got.size());
        assertEquals(plain.got, hidden.got);
    }
}
