package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.time.Instant;
import java.util.UUID;
import net.minecraft.util.Crypt;

/** 1.19.2's {@code MessageSigner} (removed in 1.19.3): who signs a chat message, when, and its salt; 1.21.1 puts the time and salt in the signed body. */
public record LegacyMessageSigner1192(UUID profileId, Instant timeStamp, long salt) {
    public static LegacyMessageSigner1192 create(UUID profileId) {
        return new LegacyMessageSigner1192(profileId, Instant.now(), Crypt.SaltSupplier.getLong());
    }
}
