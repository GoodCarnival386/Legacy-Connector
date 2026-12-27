package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.junit.jupiter.api.Test;

class PackPicturesTest {
    private static final ByteBuffer PNG = ByteBuffer.wrap(new byte[] {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10});
    private static final ByteBuffer OTHER = ByteBuffer.wrap(new byte[] {(byte) 0xFF, 10, 67, 0, 0, 0, 0, 0});

    @Test
    void onlyAPackResourceThatIsNoPngSkipsTheCheck() throws IOException {
        InputStream pack = PackPictures.opened(new ByteArrayInputStream(new byte[0]));
        InputStream outside = new ByteArrayInputStream(new byte[0]);
        assertFalse(PackPictures.decoding(pack, () -> PackPictures.checkHeader(OTHER)));
        assertTrue(PackPictures.decoding(pack, () -> PackPictures.checkHeader(PNG)));
        assertTrue(PackPictures.decoding(pack, () -> PackPictures.checkHeader(PNG.duplicate().order(ByteOrder.LITTLE_ENDIAN))));
        assertTrue(PackPictures.decoding(outside, () -> PackPictures.checkHeader(OTHER)));
        assertTrue(PackPictures.checkHeader(OTHER), "bytes that came without a stream");
    }
}
