package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import com.google.gson.JsonObject;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;

/**
 * 1.19.2's {@code PackMetadataSectionSerializer} (gone in 1.19.3, where {@code PackMetadataSection.TYPE} reads the "pack" section).
 * A 1.19.2 jar's {@code PackMetadataSection.SERIALIZER} reads {@link #INSTANCE}; every answer is the 1.21.1 type's, so a pack asked
 * for this section answers as if asked for {@code PackMetadataSection.TYPE}.
 *
 * <p>Loss: a mod pack that tests {@code serializer instanceof PackMetadataSectionSerializer} matches the serializer a 1.19.2 mod
 * passes, not the 1.21.1 game's own {@code PackMetadataSection.TYPE}.
 */
public class PackMetadataSectionSerializer1192 implements MetadataSectionType<PackMetadataSection> {
    public static final PackMetadataSectionSerializer1192 INSTANCE = new PackMetadataSectionSerializer1192();

    public PackMetadataSectionSerializer1192() {
    }

    /** {@code PackMetadataSection.SERIALIZER}. */
    public static PackMetadataSectionSerializer1192 instance() {
        return INSTANCE;
    }

    @Override
    public String getMetadataSectionName() {
        return PackMetadataSection.TYPE.getMetadataSectionName();
    }

    @Override
    public PackMetadataSection fromJson(JsonObject json) {
        return PackMetadataSection.TYPE.fromJson(json);
    }

    @Override
    public JsonObject toJson(PackMetadataSection section) {
        return PackMetadataSection.TYPE.toJson(section);
    }
}
