package org.kylebeep.legacyconnector.core;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Which pictures may reach the image decoder without being a PNG: those read from a resource of a resource pack or a mod jar
 * ({@code Resource.open()}: atlas sprites, GUI and entity textures, palettes, fonts, colour maps and a mod's own reads of them). Up to 1.20.1 those
 * went straight to the decoder. Everything else keeps 1.21.1's header check, which guards pictures from outside: server icons and downloaded skins
 * have their own streams, and pack and world icons are not read through a {@code Resource}.
 */
public final class PackPictures {
    private PackPictures() {}

    /** The streams {@code Resource.open()} gave out (by identity: input streams do not override equals), dropped with them. */
    private static final Set<InputStream> OPENED = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static final ThreadLocal<Boolean> DECODING = new ThreadLocal<>();

    public static InputStream opened(InputStream stream) {
        if (stream != null) OPENED.add(stream);
        return stream;
    }

    public interface Decode<T> {
        T run() throws java.io.IOException;
    }

    /** Runs the decoding of what was read from {@code stream}. */
    public static <T> T decoding(InputStream stream, Decode<T> decode) throws java.io.IOException {
        Boolean before = DECODING.get();
        DECODING.set(stream != null && OPENED.contains(stream));
        try {
            return decode.run();
        } finally {
            DECODING.set(before);
        }
    }

    /** Whether the header check applies to these bytes: always to what starts as a PNG, and to everything that is no pack resource. */
    public static boolean checkHeader(ByteBuffer buffer) {
        if (!Boolean.TRUE.equals(DECODING.get())) return true;
        int at = buffer.position();
        return buffer.remaining() >= 4 && buffer.getInt(at) == (buffer.order() == ByteOrder.BIG_ENDIAN ? 0x89504E47 : 0x474E5089);
    }
}
