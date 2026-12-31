package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.mojang.serialization.Codec;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.gameevent.PositionSource;

/**
 * A mod's own 1.20.1 {@code PositionSourceType}: a codec for saved data, and a reader and a writer for the network. The class implements this interface
 * ({@code self:} rows of mc-bridges.tsv); 1.21.1's {@code codec()} and {@code streamCodec()} are answered by {@link LateGaps1201}, which asks the mod through it.
 */
public interface LegacyPositionSourceType {
    Codec<?> codec();

    PositionSource read(FriendlyByteBuf buf);

    void write(FriendlyByteBuf buf, PositionSource source);
}
