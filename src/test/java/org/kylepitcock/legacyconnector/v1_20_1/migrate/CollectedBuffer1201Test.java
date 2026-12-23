package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import net.minecraft.client.renderer.RenderType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The memory of the buffer sources and builders legacy mods make again and again is given back. */
class CollectedBuffer1201Test {
    @BeforeAll
    static void boot() throws ReflectiveOperationException {
        ImmediateWithBuffers1201Test.boot();
    }

    @Test
    void aBufferNothingRefersToFreesItsMemoryOnce() {
        CollectedBuffer buffer = new CollectedBuffer(256);
        buffer.reserve(1000);
        buffer.finalize();
        assertThrows(IllegalStateException.class, buffer::build);
        assertDoesNotThrow(buffer::finalize);
        assertDoesNotThrow(buffer::close);
    }

    @Test
    void everySourceAndBuilderOfAModUsesSuchMemory() {
        CompatBufferBuilder noMemory = new CompatBufferBuilder(256);
        noMemory.freeMemory();
        assertInstanceOf(CollectedBuffer.class, new CompatBufferBuilder(256).memory());
        assertInstanceOf(CollectedBuffer.class, ClientCompat.immediate(noMemory).sharedBuffer);
        assertInstanceOf(CollectedBuffer.class, ClientCompat.immediateWithBuffers(Map.of(), noMemory).sharedBuffer);
        assertInstanceOf(CollectedBuffer.class, Round8ClientCompat.fallbackBuffer(noMemory));
        assertInstanceOf(CollectedBuffer.class, Round8ClientCompat.layerBuffers(Map.of(RenderType.gui(), noMemory)).get(RenderType.gui()));
    }
}
