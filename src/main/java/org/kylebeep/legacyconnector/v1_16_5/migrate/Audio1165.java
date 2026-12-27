package org.kylebeep.legacyconnector.v1_16_5.migrate;

import com.mojang.blaze3d.audio.Listener;
import com.mojang.blaze3d.audio.ListenerTransform;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** 1.16 sound engine members 1.19+ reshaped (round 10, blaze3d rows). */
public final class Audio1165 {
    private Audio1165() {}

    /** 1.16 {@code Listener.getListenerPosition()}: 1.19.4 keeps the listener's position in its transform. */
    public static Vec3 listenerPosition(Listener listener) {
        return listener.getTransform().position();
    }

    /** Up to 1.20.1 {@code Listener.setListenerPosition(Vec3)}: the position of the host's transform, the direction kept. */
    public static void setPosition(Listener listener, Vec3 position) {
        ListenerTransform now = listener.getTransform();
        listener.setTransform(new ListenerTransform(position, now.forward(), now.up()));
    }

    /** Up to 1.20.1 {@code Listener.setListenerOrientation(forward, up)}. */
    public static void setOrientation(Listener listener, Vector3f forward, Vector3f up) {
        listener.setTransform(new ListenerTransform(listener.getTransform().position(), new Vec3(forward.x(), forward.y(), forward.z()),
                new Vec3(up.x(), up.y(), up.z())));
    }
}
