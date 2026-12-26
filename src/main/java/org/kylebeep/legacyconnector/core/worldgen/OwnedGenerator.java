package org.kylebeep.legacyconnector.core.worldgen;

/**
 * A world generator the layer makes for a mod that has none of its own, such as the one ModLoader called {@code generateSurface} through. What the layer
 * learns about a generator is learnt per class (does it place ores, does it keep one-time flags, its settings): all such generators are of one class, so
 * without this the ores of one mod decided for every mod's castle, and the normal pass left stone-replacing walls to a deep pass that did not build them
 * (Scapecraft 1.6.4, #747).
 */
public interface OwnedGenerator {
    /** The mod's class whose code the generator runs. */
    Class<?> mcc$owner();

    /** The name its structure is registered under in the generator's namespace; worlds keep it. */
    String mcc$registryName();

    /** The class that stands for a generator: its own, or the mod's class behind a generator of the layer's. */
    static Class<?> classOf(Object generator) {
        return generator instanceof OwnedGenerator owned ? owned.mcc$owner() : generator.getClass();
    }
}
