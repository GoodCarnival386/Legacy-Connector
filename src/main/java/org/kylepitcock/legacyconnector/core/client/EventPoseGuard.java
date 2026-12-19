package org.kylepitcock.legacyconnector.core.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A translated mod's listener of a render event that hands it the frame's pose stack ({@code RenderLivingEvent}, {@code RenderPlayerEvent},
 * {@code RenderLevelStageEvent}, {@code RenderHighlightEvent}, GUI events through their {@code GuiGraphics}...) that returns with pose entries still
 * pushed: the game's own renderer then ended the frame with "Pose stack not empty" (ATM 7 client run, after the entity pass). The entries the listener
 * left are popped and the mod and event named once. Client only: the caller asks on the client.
 */
public final class EventPoseGuard {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Render");
    private static final Map<Class<?>, Method> ACCESSORS = new ConcurrentHashMap<>();
    private static final Method NONE;
    private static final Set<String> LEAKED = ConcurrentHashMap.newKeySet();

    static {
        try {
            NONE = Object.class.getMethod("hashCode");
        } catch (NoSuchMethodException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private EventPoseGuard() {}

    /** The event's pose stack and its top entry before the listener, or null when the event carries none. */
    public static Object[] before(Object event) {
        PoseStack pose = poseOf(event);
        return pose == null ? null : new Object[] {pose, pose.last()};
    }

    /** Pops what the listener left above the entry {@link #before} saw. */
    public static void after(Object[] state, String modId, Object event) {
        if (state == null) return;
        PoseStack pose = (PoseStack) state[0];
        Object top = state[1];
        if (pose.last() == top) return;
        int popped = 0;
        while (pose.last() != top && !pose.clear()) {
            pose.popPose();
            popped++;
        }
        if (LEAKED.add(modId + " " + event.getClass().getName()))
            LOG.warn("Legacy Connector: {}'s listener of {} returned with {} pose entr{} still pushed; popped (logged once)", modId,
                    event.getClass().getSimpleName(), popped, popped == 1 ? "y" : "ies");
    }

    static PoseStack poseOf(Object event) {
        Method m = ACCESSORS.computeIfAbsent(event.getClass(), EventPoseGuard::accessor);
        if (m == NONE) return null;
        try {
            Object out = m.invoke(event);
            if (out instanceof PoseStack p) return p;
            if (out instanceof net.minecraft.client.gui.GuiGraphics g) return g.pose();
            return null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static Method accessor(Class<?> type) {
        for (String name : new String[] {"getPoseStack", "getGuiGraphics"}) {
            try {
                Method m = type.getMethod(name);
                Class<?> r = m.getReturnType();
                if (PoseStack.class.isAssignableFrom(r) || net.minecraft.client.gui.GuiGraphics.class.isAssignableFrom(r)) return m;
            } catch (NoSuchMethodException ignored) {
                // next
            }
        }
        return NONE;
    }
}
