package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import org.kylepitcock.legacyconnector.mixinplugin.LegacyHookTargets;

/**
 * Whether a translated mixin hooks one of the zip pack's put-back 1.19.2 reads ({@code FilePackResourcesLegacy1201Mixin}): {@code getResource(String)},
 * {@code hasResource(String)} or {@code getResources(type, namespace, path, filter)}. Only then does 1.21.1 read zip packs through them. The hooks are
 * recorded while Mixin prepares the class, before any pack is read, so the answer is taken once.
 */
public final class LegacyPackReads1201 {
    private static final String OWNER = "net/minecraft/server/packs/FilePackResources";
    private static volatile Boolean hooked;

    private LegacyPackReads1201() {}

    public static boolean hooked() {
        Boolean h = hooked;
        if (h == null) {
            h = LegacyHookTargets.hooked(OWNER, "getResource", "(Ljava/lang/String;)Ljava/io/InputStream;")
                    || LegacyHookTargets.hooked(OWNER, "hasResource", "(Ljava/lang/String;)Z")
                    || LegacyHookTargets.hooked(OWNER, "getResources",
                            "(Lnet/minecraft/server/packs/PackType;Ljava/lang/String;Ljava/lang/String;Ljava/util/function/Predicate;)Ljava/util/Collection;");
            hooked = h;
        }
        return h;
    }

    /** Tests: sets the answer (null asks the hooks again). */
    static void set(Boolean value) {
        hooked = value;
    }
}
