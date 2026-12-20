package org.kylepitcock.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.mojang.blaze3d.vertex.PoseStack;
import org.junit.jupiter.api.Test;

/** A render event listener that leaves pose entries pushed is balanced after it ("Pose stack not empty" in the ATM 7 client run). */
class EventPoseGuardTest {
    public static final class RenderSomething {
        private final PoseStack pose;

        RenderSomething(PoseStack pose) {
            this.pose = pose;
        }

        public PoseStack getPoseStack() {
            return pose;
        }
    }

    public static final class Plain {}

    @Test
    void entriesALeakyListenerLeftArePopped() {
        PoseStack pose = new PoseStack();
        PoseStack.Pose top = pose.last();
        RenderSomething event = new RenderSomething(pose);
        Object[] state = EventPoseGuard.before(event);
        pose.pushPose();   // the listener's push, never popped
        pose.pushPose();
        EventPoseGuard.after(state, "somemod", event);
        assertSame(top, pose.last());
    }

    @Test
    void entriesAListenerPoppedBelowItsOwnArePutBack() {
        PoseStack pose = new PoseStack();
        pose.pushPose();
        pose.translate(1F, 2F, 3F);
        PoseStack.Pose top = pose.last();
        RenderSomething event = new RenderSomething(pose);
        Object[] state = EventPoseGuard.before(event);
        pose.popPose();   // pops what the caller pushed
        pose.popPose();   // and the last one: the stack is empty
        EventPoseGuard.after(state, "somemod", event);
        assertSame(top, pose.last());
        assertEquals(2, EventPoseGuard.entries(pose).size());
        pose.popPose();
        org.junit.jupiter.api.Assertions.assertTrue(pose.clear(), "the caller's own pop finds its entry");
    }

    @Test
    void aStackThatArrivesEmptyGetsAnIdentityEntry() {
        PoseStack pose = new PoseStack();
        pose.popPose();
        RenderSomething event = new RenderSomething(pose);
        Object[] state = EventPoseGuard.before(event);
        org.junit.jupiter.api.Assertions.assertNotNull(pose.last());
        EventPoseGuard.after(state, "somemod", event);
        assertEquals(1, EventPoseGuard.entries(pose).size());
    }

    @Test
    void anEventWithoutAPoseStackIsLeftAlone() {
        assertNull(EventPoseGuard.before(new Plain()));
    }
}
