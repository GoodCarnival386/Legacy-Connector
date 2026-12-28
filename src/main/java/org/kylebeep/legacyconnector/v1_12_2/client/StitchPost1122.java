package org.kylebeep.legacyconnector.v1_12_2.client;

/**
 * When {@code TextureStitchEvent.Post} goes out. Forge 1.8.9 to 1.12.2 stitched the block atlas while it loaded the models and sent the event at the
 * end of that (TextureMap.finishLoading), then baked the models and sent ModelBakeEvent: a handler of the bake event uses the sprites its Post handler
 * took. The game now uploads the atlas after the bake, but the places of its sprites are known before, so the event goes out then, once a load.
 */
final class StitchPost1122 {
    private final Runnable event;
    private boolean sent;

    StitchPost1122(Runnable event) {
        this.event = event;
    }

    /** The sprites have their places and the models come next. {@code place} gives them to the legacy sprites. */
    void beforeBake(Runnable place) {
        sent = true;
        guarded("placing the legacy sprites before the models", place);
        send();
    }

    /** The atlas is uploaded. An atlas built without a bake before it sends its event here. */
    void atlasBuilt(Runnable place) {
        place.run();
        if (!sent) send();
        sent = false;
    }

    private void send() {
        guarded("posting TextureStitchEvent.Post", event);
    }

    private static void guarded(String what, Runnable work) {
        try {
            work.run();
        } catch (RuntimeException | LinkageError e) {
            RenderErrors1122.report(what, e);
        }
    }
}
