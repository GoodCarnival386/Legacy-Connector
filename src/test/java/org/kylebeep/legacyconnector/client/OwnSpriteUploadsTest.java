package org.kylebeep.legacyconnector.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The pictures of a sprite that redraws itself, while nobody draws it. */
class OwnSpriteUploadsTest {
    private final Object sprite = new Object();
    private final List<String> sent = new ArrayList<>();
    private boolean only = true, drawn;
    private int frame;

    private final OwnSpriteUploads.Sight sight = new OwnSpriteUploads.Sight() {
        @Override
        public boolean limits() {
            return only;
        }

        @Override
        public boolean drawn() {
            return drawn;
        }

        @Override
        public void ticked() {
            drawn = false;
        }

        @Override
        public Object mark() {
            return "mark";
        }
    };

    private Thread before;
    private java.util.function.Consumer<Runnable> atlas;

    /** The render thread the game's class knows; given back after each test, the tests after this one share the game. */
    private static java.lang.reflect.Field renderThread() throws ReflectiveOperationException {
        var f = RenderSystem.class.getDeclaredField("renderThread");
        f.setAccessible(true);
        return f;
    }

    @BeforeEach
    void noAtlas() throws ReflectiveOperationException {
        before = (Thread) renderThread().get(null);
        renderThread().set(null, Thread.currentThread());
        atlas = OwnSpriteUploads.atlas;
        OwnSpriteUploads.atlas = Runnable::run;
    }

    @AfterEach
    void forget() throws ReflectiveOperationException {
        OwnSpriteUploads.clear();
        OwnSpriteUploads.atlas = atlas;
        renderThread().set(null, before);
    }

    /** The shim's upload: goes out unless it is kept. */
    private void upload(int picture, int width, int x) {
        int[][] levels = {{picture}};
        if (!OwnSpriteUploads.keep(levels, width, 16, x, 32)) sent.add("at " + x + ": " + picture);
    }

    private void tick(Runnable redraw) {
        OwnSpriteUploads.tick(sprite, sight, 16, 16, 64, 32, redraw, p -> sent.add("at " + p.x() + ": " + p.levels()[0][0]));
    }

    private void frame() {
        tick(() -> upload(++frame, 16, 64));
    }

    @Test
    void aSpriteNobodyDrawsRunsOnButIsNotSent() {
        for (int i = 0; i < 5; i++) frame();
        assertEquals(5, frame, "the class is asked each tick");
        assertEquals(List.of(), sent);
        drawn = true;
        tick(() -> {}); // drawn again between two frames: the last one, not the picture of long ago
        assertEquals(List.of("at 64: 5"), sent);
        tick(() -> {});
        drawn = true;
        tick(() -> {});
        assertEquals(1, sent.size(), "sent once");
    }

    /** It comes into view between two ticks: the picture of now goes out before it is drawn, not with the next tick. */
    @Test
    void aSpriteIsRightInItsFirstFrame() {
        for (int i = 0; i < 5; i++) frame();
        OwnSpriteUploads.marked("another");
        assertEquals(List.of(), sent);
        OwnSpriteUploads.marked("mark");
        assertEquals(List.of("at 64: 5"), sent);
        drawn = true;
        OwnSpriteUploads.marked("mark");
        assertEquals(1, sent.size(), "sent once");
        frame();
        assertEquals(List.of("at 64: 5", "at 64: 6"), sent, "and goes on");
        OwnSpriteUploads.marked("mark");
        assertEquals(2, sent.size());
    }

    @Test
    void aDrawnSpriteIsSentEachTickOnce() {
        for (int i = 0; i < 3; i++) {
            drawn = true;
            tick(() -> {
                upload(++frame, 16, 64);
                upload(-frame, 16, 64); // the blend over the frame just sent, as classes that blend do
            });
        }
        assertEquals(List.of("at 64: -1", "at 64: -2", "at 64: -3"), sent);
    }

    @Test
    void anythingButAWholePictureGoesOutAtOnce() {
        tick(() -> {
            upload(1, 8, 64);
            upload(2, 16, 80);
        });
        assertEquals(List.of("at 64: 1", "at 80: 2"), sent);
        assertFalse(OwnSpriteUploads.keep(new int[][] {{3}}, 16, 16, 64, 32), "nothing is kept outside a tick");
    }

    @Test
    void withTheOptionOffEveryPictureIsSent() {
        frame();
        only = false;
        frame();
        assertEquals(List.of("at 64: 1", "at 64: 2"), sent);
        OwnSpriteUploads.tick(sprite, null, 16, 16, 64, 32, () -> upload(9, 16, 64), p -> sent.add("kept"));
        assertEquals("at 64: 9", sent.get(2), "no Sodium");
    }

    @Test
    void aClassThatFailsLeavesNothingBehind() {
        try {
            tick(() -> {
                throw new IllegalStateException("no compass");
            });
        } catch (IllegalStateException e) {
            // the caller reports it
        }
        upload(4, 16, 64);
        assertEquals(List.of("at 64: 4"), sent);
    }
}
