package org.kylebeep.legacyconnector.v1_7_10.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.function.Consumer;
import org.joml.Matrix4f;

/**
 * What a legacy model part knows about other layers that lie exactly on it; every ModelRenderer has one. A renderer mod may write a box in a way of its own
 * ({@link CornerByCorner}), which is fast but differs in the last bits from the game's way that our own buffers take. Only where two layers in one place go
 * different ways does that show, as stripes, so only such parts are kept from the fast way. Armor knows its layers before it draws the first
 * ({@link RenderContext#setLayersMatch}); all else is remembered from the draws of the same object before.
 */
public final class PartLayers {
    private final Consumer<Boxes> boxes;
    /** A layer that went the other way lies exactly on it. */
    private boolean matched;
    /** For a part drawn through one of our buffers: the frame it was last noted in, and the frames a layer under or over it was looked for. */
    private long notedIn = -1;
    private int looked;

    /** {@code boxes} names the part's boxes to the sink it is given. */
    public PartLayers(Consumer<Boxes> boxes) {
        this.boxes = boxes;
    }

    /** Whether the part takes the game's way like the layer on it. */
    boolean cornerByCorner() {
        return matched;
    }

    /** The boxes of a part at the place it is drawn, as one number each. */
    public static final class Boxes {
        private final Matrix4f pose;
        private final Keys to;

        private Boxes(Matrix4f pose, Keys to) {
            this.pose = pose;
            this.to = to;
        }

        public void box(float x1, float y1, float z1, float x2, float y2, float z2, float grow) {
            long h = 17;
            for (float f : new float[] {pose.m00(), pose.m01(), pose.m02(), pose.m10(), pose.m11(), pose.m12(), pose.m20(), pose.m21(), pose.m22(), pose.m30(),
                    pose.m31(), pose.m32(), x1, y1, z1, x2, y2, z2, grow}) {
                h = it.unimi.dsi.fastutil.HashCommon.mix(h * 31 + Float.floatToIntBits(f + 0.0F)); // -0 is 0
            }
            to.at(h);
        }
    }

    private interface Keys {
        void at(long key);
    }

    /**
     * The object being drawn. Two layers match only when their matrices are the same to the last bit, so that is what is compared. Comparing costs more than
     * the fast way saves, so it is done for a few frames only, after a part went through one of our buffers in an object that also has parts going the fast
     * way: what is drawn the fast way alone pays for two comparisons of numbers. Such a part counts from its second frame on; models made anew for every
     * frame would have everything compared for ever.
     */
    static final class Watch {
        private static final int FRAMES = 8;

        private final ArrayList<PartLayers> ours = new ArrayList<>();
        private final Long2ObjectOpenHashMap<PartLayers> fastAt = new Long2ObjectOpenHashMap<>(), oursAt = new Long2ObjectOpenHashMap<>();
        private boolean fast;
        private long until = -1;
        private Class<?> type;
        private boolean ownWay;

        /** {@link CornerByCorner#hasOwnWay}, which nearly always is asked about the same class again. */
        boolean ownWay(VertexConsumer buffer) {
            Class<?> now = buffer.getClass();
            if (now != type) {
                ownWay = CornerByCorner.hasOwnWay(buffer);
                type = now;
            }
            return ownWay;
        }

        /** A part is drawn at {@code pose}, {@code own}: the renderer mod's way, else through one of our buffers. */
        void drawn(PartLayers part, Matrix4f pose, boolean own) {
            long frame = KeptDraw.frame();
            if (own) fast = true;
            else if (part.looked < FRAMES && part.notedIn != frame) ours.add(part);
            if (frame <= until) compare(part, pose, own);
        }

        private void compare(PartLayers part, Matrix4f pose, boolean own) {
            part.boxes.accept(new Boxes(pose, key -> {
                (own ? fastAt : oursAt).put(key, part);
                PartLayers other = (own ? oursAt : fastAt).get(key);
                if (other != null) part.matched = other.matched = true;
            }));
        }

        /** The object is drawn. */
        void end() {
            if (!ours.isEmpty()) look();
            fast = false;
            if (!fastAt.isEmpty()) fastAt.clear();
            if (!oursAt.isEmpty()) oursAt.clear();
        }

        private void look() {
            long frame = KeptDraw.frame();
            for (PartLayers part : ours) {
                if (part.notedIn >= 0 && part.notedIn != frame && fast) {
                    part.looked++;
                    until = frame + 2; // this frame's other objects, the next frame, and one more for what is not drawn in each
                }
                part.notedIn = frame;
            }
            ours.clear();
        }
    }
}
