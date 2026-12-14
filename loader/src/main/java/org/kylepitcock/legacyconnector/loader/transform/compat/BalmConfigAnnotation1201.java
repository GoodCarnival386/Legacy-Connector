package org.kylepitcock.legacyconnector.loader.transform.compat;

import java.util.ArrayList;
import java.util.List;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

/**
 * Balm config classes of the 1.19.2 and 1.20.1 Balm API (4.x to 7.x) under the native Balm of 1.21.1 (21.x).
 *
 * <p>The old API named a config class with Cloth AutoConfig's {@code @Config(name = "waystones")}, and the class implements {@code BalmConfigData}. Balm 21
 * still offers the old entry points ({@code registerConfig(Class, Function)}, {@code getActive}) and reads the old field annotations ({@code @Comment},
 * {@code @Synced}, {@code @ExpectedType}), but it takes the config's id only from its own {@code @Config("waystones")}. Without it, it threw
 * "missing a @Config annotation" and the mod failed to construct. This adds Balm's annotation with the same name, so Balm 21 builds the schema
 * {@code waystones:common}, the same {@code <name>-common} config the old Balm wrote. The AutoConfig annotation stays, so a translated old Balm still
 * reads it, and if the annotation class is absent the JVM skips it.
 */
public final class BalmConfigAnnotation1201 {
    static final String DATA = "net/blay09/mods/balm/api/config/BalmConfigData";
    static final String AUTOCONFIG = "Lme/shedaniel/autoconfig/annotation/Config;";
    static final String BALM = "Lnet/blay09/mods/balm/api/config/Config;";

    private BalmConfigAnnotation1201() {}

    /** Adds {@code @net.blay09.mods.balm.api.config.Config(name)} to a Balm config class named by AutoConfig; 1 when added. */
    public static int apply(ClassNode node) {
        if (node.interfaces == null || !node.interfaces.contains(DATA) || node.visibleAnnotations == null) return 0;
        String name = null;
        for (AnnotationNode a : node.visibleAnnotations) {
            if (a.desc.equals(BALM)) return 0;
            if (a.desc.equals(AUTOCONFIG) && a.values != null) {
                for (int i = 0; i + 1 < a.values.size(); i += 2) if ("name".equals(a.values.get(i)) && a.values.get(i + 1) instanceof String s) name = s;
            }
        }
        if (name == null || name.isEmpty()) return 0;
        AnnotationNode balm = new AnnotationNode(BALM);
        balm.values = new ArrayList<>(List.of("value", name));
        node.visibleAnnotations.add(balm);
        return 1;
    }
}
