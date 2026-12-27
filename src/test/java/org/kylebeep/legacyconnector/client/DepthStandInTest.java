package org.kylebeep.legacyconnector.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** How many full-screen depth copies the handlers of the world's last event cost, and in which order they come. */
class DepthStandInTest {
    private final List<String> log = new ArrayList<>();
    private boolean canKeep = true, onScreen = true;
    private final DepthStandIn depth = new DepthStandIn(new DepthStandIn.Copies() {
        @Override
        public boolean keep() {
            log.add("keep");
            return canKeep;
        }

        @Override
        public boolean onScreen() {
            return onScreen;
        }

        @Override
        public boolean putIn() {
            log.add("in");
            return true;
        }

        @Override
        public void putBack() {
            log.add("back");
        }
    });

    private void frame(boolean draws) {
        depth.frame(true);
        depth.draw(() -> {
            log.add("handler");
            if (draws) {
                depth.drawing();
                log.add("drawn");
            }
        }, () -> {
            log.add("finish");
        });
    }

    @Test
    void handlersThatDrawNothingCostNoCopy() {
        for (int i = 0; i < 1000; i++) frame(false);
        assertEquals(0, log.stream().filter(s -> s.equals("keep") || s.equals("in") || s.equals("back")).count());
    }

    @Test
    void aDrawingGetsTheDepthFromItsSecondFrameOn() {
        frame(true);
        assertEquals(List.of("handler", "drawn", "finish"), log);
        log.clear();
        frame(true);
        assertEquals(List.of("keep", "handler", "in", "drawn", "finish", "back"), log);
    }

    @Test
    void aPauseKeepsItReadyForAWhile() {
        frame(true);
        for (int i = 0; i < DepthStandIn.KEEP - 2; i++) frame(false);
        log.clear();
        frame(true);
        assertEquals(List.of("keep", "handler", "in", "drawn", "finish", "back"), log);
        for (int i = 0; i < DepthStandIn.KEEP; i++) frame(false);
        log.clear();
        for (int i = 0; i < 50; i++) frame(false);
        assertEquals(0, log.stream().filter(s -> s.equals("keep")).count());
    }

    @Test
    void twoVersionsShareOneKeptDepth() {
        frame(true);
        log.clear();
        depth.frame(true);
        for (int i = 0; i < 2; i++) depth.draw(depth::drawing, () -> {});
        assertEquals(List.of("keep", "in", "back", "in", "back"), log);
    }

    @Test
    void theRealDepthComesBackAfterAFailure() {
        frame(true);
        depth.frame(true);
        log.clear();
        assertThrows(IllegalStateException.class, () -> depth.draw(() -> {
            depth.drawing();
            throw new IllegalStateException();
        }, () -> log.add("finish")));
        assertEquals(List.of("in", "finish", "back"), log);
    }

    @Test
    void aDrawingInATargetOfTheModsWaitsForTheScreen() {
        frame(true);
        depth.frame(true);
        log.clear();
        depth.draw(() -> {
            onScreen = false;
            depth.drawing();
            log.add("map");
            onScreen = true;
            depth.drawing();
            depth.drawing();
            log.add("beam");
        }, () -> {});
        assertEquals(List.of("map", "in", "beam", "back"), log);
    }

    @Test
    void whatAHandlerLeftBatchedIsDrawnAtTheEndWithTheKeptDepth() {
        for (int i = 0; i < 2; i++) {
            log.clear();
            depth.frame(true);
            depth.draw(() -> log.add("batched"), () -> {
                depth.drawing();
                log.add("drawn");
            });
        }
        assertEquals(List.of("keep", "batched", "in", "drawn", "back"), log);
        log.clear();
        depth.drawing(); // the frame is over: the game's own drawing changes nothing
        assertEquals(List.of(), log);
    }

    @Test
    void aHandlerThatRendersTheLevelAgainAfterItDrewKeepsTheDepthInPlace() {
        frame(true);
        log.clear();
        depth.frame(true);
        depth.draw(() -> {
            depth.drawing();
            frame(true);
            depth.drawing();
            log.add("outer");
        }, () -> log.add("end"));
        assertEquals(List.of("keep", "in", "handler", "drawn", "finish", "outer", "end", "back"), log);
        log.clear();
        frame(true);
        assertEquals(List.of("keep", "handler", "in", "drawn", "finish", "back"), log);
    }

    @Test
    void aHandlerThatRendersTheLevelAgainBeforeItDrawsStillGetsTheDepth() {
        frame(true);
        depth.frame(true);
        log.clear();
        depth.draw(() -> {
            depth.draw(depth::drawing, () -> {});
            depth.drawing();
            log.add("outer");
        }, () -> {});
        assertEquals(List.of("in", "back", "in", "outer", "back"), log);
    }

    @Test
    void drawingOnlyInATargetOfTheModsCostsNoCopy() {
        onScreen = false;
        for (int i = 0; i < 1000; i++) frame(true);
        assertEquals(0, log.stream().filter(s -> s.equals("keep") || s.equals("in") || s.equals("back")).count());
    }

    @Test
    void nothingIsExchangedWithoutAKeptDepth() {
        frame(true);
        canKeep = false;
        log.clear();
        frame(true);
        assertEquals(List.of("keep", "handler", "drawn", "finish"), log);
    }

    @Test
    void aFailedRestoreDoesNotPoisonTheNextFrame() {
        var scope = new DepthStandIn(new DepthStandIn.Copies() {
            boolean fail = true;
            public boolean keep() { log.add("keep"); return true; }
            public boolean onScreen() { return true; }
            public boolean putIn() { log.add("in"); return true; }
            public void putBack() {
                log.add("back");
                if (fail) {
                    fail = false;
                    throw new IllegalStateException();
                }
            }
        });
        scope.draw(scope::drawing, () -> {});
        scope.frame(true);
        assertThrows(IllegalStateException.class, () -> scope.draw(scope::drawing, () -> {}));
        scope.frame(true);
        scope.draw(scope::drawing, () -> {});
        assertEquals(List.of("keep", "in", "back", "keep", "in", "back"), log);
    }
}
