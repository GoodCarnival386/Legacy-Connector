package com.mrcrayfish.framework.api.network;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;

/** The shape of Framework 0.13's interface (Minecraft 1.21.1), as far as the layer calls it; only the tests see it. */
public interface FrameworkNetworkBuilder {
    <T> FrameworkNetworkBuilder registerPlayMessage(String name, Class<T> type, StreamCodec<RegistryFriendlyByteBuf, T> codec, BiConsumer<T, MessageContext> handler, PacketFlow flow);

    <T> FrameworkNetworkBuilder registerConfigurationMessage(String name, Class<T> type, StreamCodec<FriendlyByteBuf, T> codec,
            BiFunction<T, Consumer<Runnable>, FrameworkResponse> handler, Supplier<List<T>> messages);

    Object build();
}
