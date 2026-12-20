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
 * left are popped and the mod and event named once. A listener that pops entries it did not push gets them back (the top entry the event came with,
 * and copies of it), and a stack that arrives empty (an earlier caller popped too many) gets an identity entry: otherwise the next reader of the
 * stack, this guard included, ended the game with {@code NoSuchElementException} (ATM 8 client run, a HUD layer event). Client only: the caller asks
 * on the client.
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

    /** The event's pose stack, its top entry and its depth before the listener, or null when the event carries none. */
    public static Object[] before(Object event) {
        PoseStack pose = poseOf(event);
        if (pose == null) return null;
        java.util.Deque<PoseStack.Pose> entries = entries(pose);
        if (entries != null && entries.isEmpty()) {
            entries.addLast(new PoseStack().last());
            if (LEAKED.add("empty " + event.getClass().getName()))
                LOG.warn("Legacy Connector: the pose stack of {} arrived empty (popped too often before); an identity entry was put back (logged once)",
                        event.getClass().getSimpleName());
        }
        return new Object[] {pose, pose.last(), entries == null ? -1 : entries.size()};
    }

    /** Pops what the listener left above the entry {@link #before} saw, or puts back what it popped below it. */
    public static void after(Object[] state, String modId, Object event) {
        if (state == null) return;
        PoseStack pose = (PoseStack) state[0];
        PoseStack.Pose top = (PoseStack.Pose) state[1];
        int depth = state.length > 2 ? (Integer) state[2] : -1;
        java.util.Deque<PoseStack.Pose> entries = entries(pose);
        if (entries != null && depth > 0 && entries.size() < depth) {
            int restored = depth - entries.size();
            // the entries below the top are the caller's; the listener only ever saw the top one, which goes back with copies of it under it
            while (entries.size() < depth - 1) entries.addLast(entries.isEmpty() ? new PoseStack().last() : copy(entries.peekLast()));
            entries.addLast(top);
            if (LEAKED.add("over " + modId + " " + event.getClass().getName()))
                LOG.warn("Legacy Connector: {}'s listener of {} popped {} pose entr{} it did not push; put back (logged once)", modId,
                        event.getClass().getSimpleName(), restored, restored == 1 ? "y" : "ies");
            return;
        }
        if (entries != null && entries.isEmpty()) return;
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

    private static PoseStack.Pose copy(PoseStack.Pose pose) {
        PoseStack p = new PoseStack();
        p.last().pose().set(pose.pose());
        p.last().normal().set(pose.normal());
        return p.last();
    }

    private static volatile java.lang.reflect.Field entriesField;

    /** The stack's entries (its private deque), or null when it cannot be read. */
    @SuppressWarnings("unchecked")
    static java.util.Deque<PoseStack.Pose> entries(PoseStack pose) {
        try {
            java.lang.reflect.Field f = entriesField;
            if (f == null) {
                for (java.lang.reflect.Field c : PoseStack.class.getDeclaredFields()) {
                    if (java.util.Deque.class.isAssignableFrom(c.getType())) {
                        c.setAccessible(true);
                        entriesField = f = c;
                        break;
                    }
                }
                if (f == null) return null;
            }
            return (java.util.Deque<PoseStack.Pose>) f.get(pose);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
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
