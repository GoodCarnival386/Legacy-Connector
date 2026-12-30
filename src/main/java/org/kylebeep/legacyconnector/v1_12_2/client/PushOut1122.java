package org.kylebeep.legacyconnector.v1_12_2.client;

import java.lang.ref.WeakReference;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraftforge.client.event.PlayerSPPushOutOfBlocksEvent;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.AABB;
import org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122;

/**
 * 1.12.2's {@code PlayerSPPushOutOfBlocksEvent}: posted once a tick for the local player, before the game pushes the player out of a block. A
 * handler that cancels it stops the push (a portal in a wall: the player stands in the wall for a moment), and one that gives another box
 * moves the height the blocks are looked for at ({@code minY + 0.5} in {@code EntityPlayerSP.onLivingUpdate}).
 */
public final class PushOut1122 {
    /** What the handlers said: no push at all, or how much higher to look. */
    record Answer(boolean stopped, double lift) {}

    private static final Answer NONE = new Answer(false, 0.0D);
    private static WeakReference<LocalPlayer> askedFor = new WeakReference<>(null);
    private static int askedIn;
    private static Answer answer = NONE;

    private PushOut1122() {}

    /** Whether a handler keeps this player from being pushed out in this tick. */
    public static boolean stops(LocalPlayer player) {
        return ask(player).stopped;
    }

    /** The box whose height decides which blocks the player is stuck in. */
    public static AABB box(LocalPlayer player, AABB own) {
        double lift = ask(player).lift;
        return lift == 0.0D ? own : own.move(0.0D, lift, 0.0D);
    }

    /** The answer of this tick; the event is posted the first time it is asked for. */
    static Answer ask(LocalPlayer player) {
        if (askedFor.get() == player && askedIn == player.tickCount) return answer;
        askedFor = new WeakReference<>(player);
        askedIn = player.tickCount;
        answer = NONE;
        if (MinecraftForge.EVENT_BUS.mcc$hasListeners(PlayerSPPushOutOfBlocksEvent.class) && EntityBridge1122.wrap(player) instanceof EntityPlayer legacy) {
            answer = post(legacy, player.getBoundingBox());
        }
        return answer;
    }

    static Answer post(EntityPlayer player, AABB box) {
        var event = new PlayerSPPushOutOfBlocksEvent(player, AxisAlignedBB.mcc$of(box));
        if (ClientEvents1122.post(event, "player push-out")) return new Answer(true, 0.0D);
        var changed = event.getEntityBoundingBox();
        return changed == null || changed.minY == box.minY ? NONE : new Answer(false, changed.minY - box.minY);
    }
}
