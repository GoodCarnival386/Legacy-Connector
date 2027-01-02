package org.kylebeep.legacyconnector.core.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import org.kylebeep.legacyconnector.util.LegacyCallers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A block entity renderer of a translated mod that throws while drawing is left out from then on, instead of ending the game: vanilla turns any
 * exception there into a crash ("Rendering Block Entity"). A renderer of a 1.19.2 mod whose model cache needs a vertex buffer extension the layer's
 * stand-in buffer does not have took the whole client down (pack client run 39). The pose entries the failed renderer pushed are popped, so the frame
 * stays balanced. Renderers of vanilla and of modern mods fail as before.
 *
 * <p>A translated renderer that returns with pose entries still pushed (a push whose pop the translation lost) is balanced the same way and named
 * once: left in place, the frame ended with "Pose stack not empty" (ATM 7 client run). Entity renderers of translated mods go through it too.</p>
 */
public final class TranslatedRenderGuard {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Render");
    private static final java.util.Map<Class<?>, Throwable> FAILED = new ConcurrentHashMap<>();
    private static final Set<Class<?>> CHECKED = ConcurrentHashMap.newKeySet();
    private static final Set<Class<?>> TRANSLATED = ConcurrentHashMap.newKeySet();
    private static final Set<Class<?>> LEAKED = ConcurrentHashMap.newKeySet();

    /** A renderer left out for now (the development survey compares the picture with and without it). */
    public static volatile Object suppressed;

    private TranslatedRenderGuard() {}

    /** Draws through {@code draw} unless the renderer already failed; contains a translated renderer's failure. */
    public static void render(Object renderer, PoseStack pose, Runnable draw) {
        render(renderer, pose, draw, TranslatedRenderGuard::translated);
    }

    static void render(Object renderer, PoseStack pose, Runnable draw, Predicate<Class<?>> translated) {
        Class<?> type = renderer.getClass();
        if (renderer == suppressed || FAILED.containsKey(type)) return;
        if (!translated.test(type)) {
            draw.run();
            return;
        }
        int depth = EventPoseGuard.depth(pose);
        try {
            draw.run();
            int popped = popTo(pose, depth);
            if (popped > 0 && LEAKED.add(type)) LOG.warn("Legacy Connector: the renderer {} returned with {} pose entr{} still pushed; popped (logged once)",
                    type.getName(), popped, popped == 1 ? "y" : "ies");
        } catch (RuntimeException | LinkageError e) {
            popTo(pose, depth);
            if (FAILED.putIfAbsent(type, e) == null) {
                LOG.error("Legacy Connector: the renderer {} failed and is left out from now on (its blocks draw without it)", type.getName(), e);
            }
        }
    }

    private static boolean translated(Class<?> type) {
        if (CHECKED.add(type) && LegacyCallers.fromTranslatedJar(type)) TRANSLATED.add(type);
        return TRANSLATED.contains(type);
    }

    private static final Set<Object> LEAKED_BY = ConcurrentHashMap.newKeySet();

    /**
     * Pops what was pushed beyond {@code depth} ({@link #depth}) since it was read; {@code source} (an entity type, a renderer class...) is named once. Returns how many
     * entries were popped.
     */
    public static int balance(PoseStack pose, int depth, Object source) {
        int popped = popTo(pose, depth);
        if (popped > 0 && LEAKED_BY.add(source))
            LOG.warn("Legacy Connector: drawing {} left {} pose entr{} pushed (a mod's layer or render listener); popped (logged once)", source, popped,
                    popped == 1 ? "y" : "ies");
        return popped;
    }

    /** The entries on the stack, to hand to {@link #balance} afterwards. */
    public static int depth(PoseStack pose) {
        return EventPoseGuard.depth(pose);
    }

    /**
     * Brings the stack back to {@code depth} and answers how many entries were popped. Depth, not the identity of the top entry: a renderer may pop its
     * caller's entry and push a fresh one in its place (to reset the transform), which is balanced, and popping "until the old entry" then emptied
     * the stack under the world renderer (a 1.18.1 mod's drawer renderer).
     */
    private static int popTo(PoseStack pose, int depth) {
        int popped = 0;
        for (; EventPoseGuard.depth(pose) > depth && !pose.clear(); popped++) pose.popPose();
        return popped;
    }

    /** Whether the renderer was found leaving pose entries pushed (tests). */
    static boolean leaked(Class<?> type) {
        return LEAKED.contains(type);
    }

    /** Whether a renderer of this class failed and is left out. */
    public static boolean failed(Class<?> type) {
        return FAILED.containsKey(type);
    }

    /** The renderers left out, each with what it threw (the gameplay driver reports them). */
    public static java.util.Map<Class<?>, Throwable> failures() {
        return java.util.Collections.unmodifiableMap(FAILED);
    }
}
