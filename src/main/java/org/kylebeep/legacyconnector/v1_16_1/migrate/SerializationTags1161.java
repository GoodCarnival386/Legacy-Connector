package org.kylebeep.legacyconnector.v1_16_1.migrate;

import org.kylebeep.legacyconnector.v1_17_1.migrate.TagContainer1171;

/** Minecraft 1.16.1's {@code SerializationTags}, itself the tag container; 1.16.2 made it the holder of a {@code TagContainer}. */
public class SerializationTags1161 extends TagContainer1171 {
    private static final SerializationTags1161 INSTANCE = new SerializationTags1161();

    public static SerializationTags1161 getInstance() {
        return INSTANCE;
    }

    /** The game swapped the global container on reload; the host keeps its registries' tags current itself. */
    public static void bind(SerializationTags1161 tags) {
    }
}
