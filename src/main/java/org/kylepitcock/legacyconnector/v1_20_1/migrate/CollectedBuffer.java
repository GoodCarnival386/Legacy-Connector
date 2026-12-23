package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;

/**
 * Vertex memory the layer allocates for a legacy mod's builder or buffer source, freed when nothing refers to it any more. The game's own buffers live as long
 * as the game or are closed by their owner; a legacy mod does neither: {@code MultiBufferSource.immediate(Tesselator.getInstance().getBuilder())} in a
 * render method makes a source every frame (it cost nothing, the tesselator's memory was used), and until 1.16.5 a builder's memory was a direct
 * {@code ByteBuffer} the garbage collector freed. The memory is outside the heap, so each one was lost for good.
 *
 * <p>A finalizer on the buffer itself and not a cleaner on the source or the builder: a consumer, a started builder and a finished mesh all refer to the buffer
 * and may outlive the object the mod made it with.
 */
final class CollectedBuffer extends ByteBufferBuilder {
    CollectedBuffer(int capacity) {
        super(capacity);
    }

    /** Closing twice does nothing: a buffer its owner closed is left alone. */
    @Override
    @SuppressWarnings({"deprecation", "removal"})
    protected void finalize() {
        close();
    }
}
