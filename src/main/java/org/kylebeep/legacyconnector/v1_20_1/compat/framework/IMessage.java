package org.kylebeep.legacyconnector.v1_20_1.compat.framework;

import net.minecraft.network.FriendlyByteBuf;

/**
 * Framework 0.7/0.8's {@code network.message.IMessage} (Minecraft 1.19.2, 1.20.1), which its 1.21.1 build dropped: a message that writes, reads and
 * handles itself. The third method, {@code handle(T, MessageContext)}, names a class of Framework, so it is not declared here; {@link FrameworkCompat}
 * calls the mod's one. Translated mods' references are renamed here ({@code forward/1.20.1/lib-classes.tsv}).
 */
public interface IMessage<T> {
    void encode(T message, FriendlyByteBuf buffer);

    T decode(FriendlyByteBuf buffer);
}
