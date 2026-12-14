package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import com.mojang.blaze3d.vertex.MeshData;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.CompatBufferBuilder;

/**
 * Minecraft 1.18.2 drew a buffer in two steps: {@code builder.end()} closed it (no result) and {@code BufferUploader.end(builder)} drew it with the
 * current shader. 1.19 made {@code end()} answer the finished buffer, 1.21.1 calls it {@code MeshData}. The first step keeps the mesh per builder, the
 * second draws it (forward stage B, mc-calls.tsv).
 */
public final class Render1182 {
    private static final Map<CompatBufferBuilder, MeshData> ENDED = Collections.synchronizedMap(new WeakHashMap<>());

    private Render1182() {}

    /** {@code bufferBuilder.end()}. */
    public static void end(CompatBufferBuilder builder) {
        MeshData mesh = builder.end();
        if (mesh != null) ENDED.put(builder, mesh);
        else ENDED.remove(builder);
    }

    /** {@code BufferUploader.end(bufferBuilder)}: draws what the builder's {@code end()} finished (nothing for a builder that got no vertex). */
    public static void upload(CompatBufferBuilder builder) {
        MeshData mesh = ENDED.remove(builder);
        if (mesh != null) com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(mesh);
    }
}
