package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.kylebeep.legacyconnector.v1_18_2.client.StandardChatListener1182;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A message the hosted {@code StandardChatListener.handle} adds for the game is added as the game was about to ({@link ChatListenerStandardLegacy1182Mixin}). */
@Mixin(value = ChatComponent.class, priority = 100)
public abstract class ChatComponentHandledLegacy1182Mixin {
    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$handled(Component message, CallbackInfo ci) {
        if (StandardChatListener1182.adding(message)) ci.cancel();
    }
}
