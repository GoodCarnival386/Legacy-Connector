package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Which stored copy a repeated draw uses, and when it goes back to being written out. */
class KeptDrawTest {
    private final List<String> made = new ArrayList<>(), released = new ArrayList<>();
    private boolean can = true;
    private final KeptDraw.Copies<String, String> copies = new KeptDraw.Copies<>() {
        @Override
        public boolean matches(String copy, String state) {
            return copy.equals(state);
        }

        @Override
        public String make(String state) {
            made.add(state);
            return can ? state : null;
        }

        @Override
        public void release(String copy) {
            released.add(copy);
        }
    };
    private final KeptDraw.Store<String, String> store = new KeptDraw.Store<>(copies);

    @Test
    void aMeshWithAPassThatCannotBeKeptIsWrittenOutAsAWhole() {
        KeptDraw.Layers mesh = new KeptDraw.Layers();
        assertFalse(mesh.writeOut(10, true, () -> 1));
        mesh.over(10, 1);
        assertTrue(mesh.writeOut(11, true, () -> 1));
        mesh.over(11, 1);
        assertTrue(mesh.writeOut(11 + KeptDraw.Layers.REMEMBERED_FRAMES, true, () -> 1));
        assertFalse(mesh.writeOut(12 + KeptDraw.Layers.REMEMBERED_FRAMES, true, () -> 1), "the pass is gone: copies again");
    }

    @Test
    void thePassMayComeFromAnotherMeshUnderTheSamePose() {
        KeptDraw.Layers mesh = new KeptDraw.Layers(), elsewhere = new KeptDraw.Layers(), glint = new KeptDraw.Layers();
        glint.over(1000, 7);
        assertFalse(mesh.writeOut(1001, true, () -> 7));
        assertFalse(elsewhere.writeOut(1001, true, () -> 8));
        glint.over(1001, 7);
        assertTrue(mesh.writeOut(1002, true, () -> 7));
        assertFalse(elsewhere.writeOut(1002, true, () -> 8), "drawn at another place");
        KeptDraw.Layers later = new KeptDraw.Layers();
        assertFalse(later.writeOut(1003, true, () -> 7));
        glint.over(1004, 7);
        assertFalse(later.writeOut(1005, true, () -> 9), "the pose of an earlier frame says nothing");
    }

    @Test
    void aMeshThatWritesNoDepthKeepsItsCopies() {
        KeptDraw.Layers sky = new KeptDraw.Layers();
        for (int frame = 2000; frame < 2010; frame++) {
            assertFalse(sky.writeOut(frame, false, () -> 3));
            sky.over(frame, 3);
        }
    }

    @Test
    void aBufferDrawnOnceIsNeverCopied() {
        assertNull(store.get("a"));
        assertEquals(List.of(), made);
    }

    @Test
    void oneCopyForEachStateOfAFrame() {
        for (int frame = 0; frame < 100; frame++) {
            store.get("stencil");
            store.get("colour");
        }
        assertEquals(List.of("colour", "stencil"), made);
        assertEquals("stencil", store.get("stencil"));
        store.release();
        assertEquals(List.of("colour", "stencil"), released);
    }

    @Test
    void aStateThatIsNewEveryTimeEndsTheCopies() {
        for (int i = 0; i < 50; i++) store.get("light " + i);
        assertEquals(KeptDraw.MIN_BAKES, made.size());
        assertEquals(made, released);
    }

    @Test
    void aLongTimeUnderOneStateDoesNotPayForACopyInEveryFrameLater() {
        for (int i = 0; i < 100_000; i++) store.get("night");
        for (int i = 0; i < 5_000; i++) store.get("dusk " + i);
        // up to 60 copies at the start, then six at each of the three to four tries after RETRY_STATE draws
        assertTrue(made.size() <= 90, made.size() + " copies");
    }

    @Test
    void theOldestCopyGoesWhenThereAreTooMany() {
        for (int i = 0; i <= KeptDraw.MAX_COPIES; i++) {
            for (int n = 0; n < 20; n++) store.get("s" + i);
        }
        assertEquals(List.of("s0"), released);
        assertNotNull(store.get("s1"));
    }

    @Test
    void aCopyStillInUseStays() {
        for (int i = 0; i <= KeptDraw.MAX_COPIES; i++) {
            for (int n = 0; n < 20; n++) store.get("s" + i);
            store.get("s0");
        }
        assertEquals(List.of("s1"), released);
    }

    @Test
    void dataThatChangesEveryFrameIsNotCopiedEveryFrame() {
        for (int frame = 0; frame < 100; frame++) {
            store.change();
            for (int n = 0; n < 3; n++) store.get("a");
        }
        assertEquals(KeptDraw.MIN_BAKES, made.size());
        assertEquals(made, released);
    }

    @Test
    void dataDrawnOnceBetweenChangesIsNeverCopied() {
        for (int frame = 0; frame < 100; frame++) {
            store.change();
            assertNull(store.get("a"));
        }
        assertEquals(List.of(), made);
    }

    @Test
    void dataThatStopsChangingIsCopiedAgain() {
        dataThatChangesEveryFrameIsNotCopiedEveryFrame();
        store.change();
        for (int n = 0; n < KeptDraw.RETRY; n++) store.get("a");
        assertNotNull(store.get("a"));
        assertEquals(KeptDraw.MIN_BAKES + 1, made.size());
    }

    @Test
    void whatCannotBeCopiedIsTriedOnce() {
        can = false;
        for (int i = 0; i < 10; i++) assertNull(store.get("a"));
        assertEquals(1, made.size());
    }

    @Test
    void statesThatSettleLaterGetCopies() {
        aStateThatIsNewEveryTimeEndsTheCopies();
        for (int i = 0; i < KeptDraw.RETRY_STATE; i++) store.get("settled");
        assertEquals("settled", store.get("settled"));
        assertEquals(KeptDraw.MIN_BAKES + 1, made.size());
    }

    /** The sky dome of The Betweenlands: one list, a dozen textures and colours in each frame. */
    @Test
    void aListWithManyStatesInAFrameKeepsThemAll() {
        KeptDraw.Store<String, String> list = new KeptDraw.Store<>(copies, KeptDraw.MAX_COPIES);
        for (int frame = 0; frame < 100; frame++) for (int n = 0; n < 12; n++) list.get("texture " + n);
        assertEquals(12, made.size());
        assertEquals(List.of(), released);
    }
}
