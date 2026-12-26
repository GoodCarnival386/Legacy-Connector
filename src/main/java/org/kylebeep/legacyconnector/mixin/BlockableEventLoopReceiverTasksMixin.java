package org.kylebeep.legacyconnector.mixin;

import java.util.function.BooleanSupplier;
import net.minecraft.util.thread.BlockableEventLoop;
import org.kylebeep.legacyconnector.core.network.ReceiverTasks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link ReceiverTasks}: what a packet receiver queues for its own thread runs right after the receiver. */
@Mixin(BlockableEventLoop.class)
public abstract class BlockableEventLoopReceiverTasksMixin {
    @Inject(method = "tell(Ljava/lang/Runnable;)V", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$keepForReceiver(Runnable task, CallbackInfo ci) {
        if (ReceiverTasks.keep((BlockableEventLoop<?>) (Object) this, task)) ci.cancel();
    }

    @Inject(method = "managedBlock", at = @At("HEAD"))
    private void legacyconnector$releaseBeforeWaiting(BooleanSupplier done, CallbackInfo ci) {
        ReceiverTasks.release((BlockableEventLoop<?>) (Object) this);
    }
}
