package org.kylebeep.legacyconnector.v1_13_2.migrate;

import java.util.ArrayList;
import java.util.List;
import net.neoforged.neoforgespi.language.ModFileScanData;

/** FML's scan of a mod's jar. Apart from the other helpers: a mixin config plugin may read it before any game class may be loaded. */
public final class ModScan1132 {
    private ModScan1132() {}

    /** {@code scanData.getAnnotations()} was a list. */
    public static List<ModFileScanData.AnnotationData> annotations(ModFileScanData data) {
        return new ArrayList<>(data.getAnnotations());
    }
}
