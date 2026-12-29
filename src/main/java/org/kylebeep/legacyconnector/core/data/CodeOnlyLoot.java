package org.kylebeep.legacyconnector.core.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Decoder;
import com.mojang.serialization.Encoder;
import com.mojang.serialization.MapCodec;

/**
 * Loot parts an old mod made in code: they run the mod's own classes and stand in no file. A part that answered one of the game's types instead was cast to that
 * type's class by whoever wrote a table out (a data dump, a loot viewer).
 */
public final class CodeOnlyLoot {
    private CodeOnlyLoot() {}

    /** The codec for the type of such a part: writing or reading it is an error that says {@code what} it is. */
    public static <T> MapCodec<T> codec(String what) {
        return MapCodec.assumeMapUnsafe(Codec.of(Encoder.error(what), Decoder.error(what)));
    }
}
