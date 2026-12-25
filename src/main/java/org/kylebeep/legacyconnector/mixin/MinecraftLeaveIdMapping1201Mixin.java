package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.kylebeep.legacyconnector.v1_20_1.migrate.IdMappings1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The client left a server and went back to its own numeric ids: Forge posted its id mapping event then, NeoForge posts nothing ({@link IdMappings1201}).
 * NeoForge goes back after a world of the client's own too, where Forge had done it, and posted, when that world's server stopped.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftLeaveIdMapping1201Mixin {
    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;Z)V", at = @At("HEAD"))
    private void legacyconnector$whoseIds(Screen next, boolean keepPacks, CallbackInfo ci, @Share("otherServer") LocalBooleanRef otherServer) {
        ClientPacketListener listener = ((Minecraft) (Object) this).getConnection(); // gone when the ids are put back
        otherServer.set(listener != null && IdMappings1201.anotherServers(listener.getConnection()));
    }

    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;Z)V",
            at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/registries/RegistryManager;revertToFrozen()V", shift = At.Shift.AFTER, remap = false))
    private void legacyconnector$idsReverted(Screen next, boolean keepPacks, CallbackInfo ci, @Share("otherServer") LocalBooleanRef otherServer) {
        if (otherServer.get()) IdMappings1201.onReverted();
    }
}
