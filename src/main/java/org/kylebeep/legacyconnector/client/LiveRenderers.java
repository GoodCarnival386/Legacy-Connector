package org.kylebeep.legacyconnector.client;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Types whose renderer the layer wrote into a dispatcher's live map after the game had built it (a 1.16 mod registers renderers at any time). A performance
 * mod copies the maps when they are built and answers {@code getRenderer} from its copy; for these types the live map answers, as in the game's own
 * method ({@code EntityRenderLiveMapMixin}, {@code BlockEntityRenderLiveMapMixin}).
 */
public final class LiveRenderers {
    private static final Set<Object> TYPES = ConcurrentHashMap.newKeySet();
    private static volatile boolean any;
    private static volatile boolean players;

    private LiveRenderers() {}

    /** The live map has a renderer for the (block) entity type that was not there when it was built. */
    public static void changed(Object type) {
        TYPES.add(type);
        any = true;
    }

    /** The live map of the players' renderers, by skin model, was changed. */
    public static void playersChanged() {
        players = true;
    }

    public static boolean players() {
        return players;
    }

    /** The live map's renderer of a type that changed, else null (whoever answers for the others goes on). */
    public static <R> R of(Map<?, R> live, Object type) {
        return any && TYPES.contains(type) ? live.get(type) : null;
    }
}
