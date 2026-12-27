package org.kylebeep.legacyconnector.v1_20_1.compat.framework;

import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;

/** Framework 0.7/0.8's {@code api.data.login.ILoginData}: data the server sends while a player joins; {@code readData} answers an error text, or nothing. */
public interface ILoginData {
    void writeData(FriendlyByteBuf buffer);

    Optional<String> readData(FriendlyByteBuf buffer);
}
