package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.Util;
import net.minecraft.client.GuiMessageTag;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.ChatListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import net.minecraft.network.chat.PlayerChatMessage;
import org.kylepitcock.legacyconnector.v1_18_2.client.StandardChatListener1182;
import org.kylepitcock.legacyconnector.v1_18_2.migrate.LegacyChatType1182;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.MixedIn1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Adds messages to the chat window through the hosted {@code StandardChatListener.handle} when a mod's mixin hooks it. */
@Mixin(ChatListener.class)
public abstract class ChatListenerStandardLegacy1182Mixin {
    @WrapOperation(method = "showMessageToPlayer", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/components/ChatComponent;addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V"))
    private void legacyconnector$player(ChatComponent chat, Component text, MessageSignature signature, GuiMessageTag tag, Operation<Void> original,
            @Local(argsOnly = true) PlayerChatMessage message) {
        if (!MixedIn1201.any(StandardChatListener1182.class)) original.call(chat, text, signature, tag);
        else StandardChatListener1182.around(LegacyChatType1182.CHAT, text, message.sender(), () -> original.call(chat, text, signature, tag));
    }

    @WrapOperation(method = {"handleSystemMessage", "lambda$handleDisguisedChatMessage$3"}, at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/components/ChatComponent;addMessage(Lnet/minecraft/network/chat/Component;)V"))
    private void legacyconnector$system(ChatComponent chat, Component text, Operation<Void> original) {
        if (!MixedIn1201.any(StandardChatListener1182.class)) original.call(chat, text);
        else StandardChatListener1182.around(LegacyChatType1182.SYSTEM, text, Util.NIL_UUID, () -> original.call(chat, text));
    }
}
