package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A failed resource reload is put on the translated mod that threw, before Minecraft drops the packs and reloads (ReloadFailure1201). */
@Mixin(Minecraft.class)
public abstract class MinecraftReloadFailureMixin {
    @Inject(method = "clearResourcePacksOnError", at = @At("HEAD"))
    private void legacyconnector$reportReloadFailure(Throwable throwable, Component message, @Coerce Object cookie, CallbackInfo ci) {
        org.kylepitcock.legacyconnector.v1_20_1.ReloadFailure1201.report(throwable);
    }
}
