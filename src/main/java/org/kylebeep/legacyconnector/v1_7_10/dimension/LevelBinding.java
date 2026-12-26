package org.kylebeep.legacyconnector.v1_7_10.dimension;

import java.lang.ref.WeakReference;

/**
 * Which level a mod dimension's generator belongs to. A dimension id names one level, but an upgraded save can load two levels of one id
 * (the named key and the old {@code legacyconnector:dim_<id>}), each with its own generator. Found by id, both generators reached the named
 * level's world provider: the second level's terrain, decoration and population ran over the first level's world. A generator is bound to
 * the level that loads with it (the first load wins); a mod chunk provider it already made over another level must be made again.
 * The level is held weakly: the server holds its levels, and registries that outlive it hold the generator.
 *
 * @param <L> the level type (a server level in the game, any object in tests)
 */
final class LevelBinding<L> {
    private WeakReference<L> own;
    private WeakReference<L> madeFor;
    private boolean made;

    /** The level this generator belongs to, null until one loads with it (then the dimension's level by id stands in). */
    synchronized L own() {
        return own == null ? null : own.get();
    }

    /**
     * Binds the generator to {@code level} when it has none yet. Returns true when the mod's chunk provider was made over another level
     * than this one (or over the level found by id, before any bound): the caller drops it, and it is made again over its own level.
     */
    synchronized boolean bind(L level) {
        if (own() != null) return false;
        own = new WeakReference<>(level);
        return made && (madeFor == null || madeFor.get() != level);
    }

    /** The mod's chunk provider was made now, over {@code level} (the bound level, or null for the level found by id). */
    synchronized void made(L level) {
        made = true;
        madeFor = level == null ? null : new WeakReference<>(level);
    }

    /** {@code level} is closed: false when the generator belongs to another one, else nothing is left of it and the next level may bind. */
    synchronized boolean release(L level) {
        L bound = own();
        if (bound != null && bound != level) return false;
        own = null;
        dropped();
        return true;
    }

    /** The mod's chunk provider was dropped (see {@link #bind}). */
    synchronized void dropped() {
        made = false;
        madeFor = null;
    }
}
