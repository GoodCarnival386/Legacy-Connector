package org.kylebeep.legacyconnector.v1_12_2;

import java.util.HashMap;
import java.util.Map;
import org.kylebeep.legacyconnector.core.Ids;

/**
 * The names of 1.12.2 mods that run next to a newer hosted copy of the same mod (Blood Magic 1.12.2 next to 1.20.1). The newer copy keeps the mod's
 * namespace in the modern game; what the 1.12.2 copy has there (blocks, items, asset and data files) is under its unit id, {@code bloodmagic_l1122}.
 * Its code, its saves and the other 1.12.2 mods know nothing of that: a legacy name says {@code bloodmagic:altar}, always the 1.12.2 one. So the
 * namespace is changed where a legacy name becomes a modern id ({@link #own}) and back where a modern id becomes a legacy name ({@link #legacy}).
 *
 * <p>The loader names the pairs ({@code legacyconnector.unitNamespaces1122}, {@code bloodmagic=bloodmagic_l1122,...}) and moves the files. There are none
 * unless two hosted versions of one mod are installed.</p>
 */
public final class UnitIds1122 {
    /** Null without such a mod. */
    private static Map<String, String> own;
    private static Map<String, String> legacy;

    static {
        use(org.kylebeep.legacyconnector.core.flags.Flags.UNIT_NAMESPACES_1122.get(""));
    }

    private UnitIds1122() {}

    /** Takes the pairs of {@code list}; the tests change them. */
    public static void use(String list) {
        Map<String, String> to = new HashMap<>(), from = new HashMap<>();
        for (String pair : list.split(",")) {
            int eq = pair.indexOf('=');
            if (eq <= 0) continue;
            to.put(pair.substring(0, eq).strip(), pair.substring(eq + 1).strip());
            from.put(pair.substring(eq + 1).strip(), pair.substring(0, eq).strip());
        }
        own = to.isEmpty() ? null : to;
        legacy = from.isEmpty() ? null : from;
    }

    /** Whether there is such a mod. */
    public static boolean any() {
        return own != null;
    }

    /** The pairs, legacy namespace to unit id. */
    public static Map<String, String> pairs() {
        return own == null ? Map.of() : own;
    }

    /** The modern namespace of a 1.12.2 one; a modern one stays as it is. */
    public static String own(String namespace) {
        return own == null ? namespace : own.getOrDefault(namespace, namespace);
    }

    /** The namespace 1.12.2 code knows of a modern one. */
    public static String legacy(String namespace) {
        return legacy == null ? namespace : legacy.getOrDefault(namespace, namespace);
    }

    /** {@link #own} for {@code namespace:path}; a name without a namespace stays. */
    public static String ownName(String name) {
        if (own == null || name == null) return name;
        int colon = name.indexOf(':');
        String to = colon <= 0 ? null : own.get(name.substring(0, colon));
        return to == null ? name : to + name.substring(colon);
    }

    /** {@link #ownName} for a file under {@code assets/<namespace>/} or {@code data/<namespace>/}, a leading slash or not. */
    public static String ownPath(String file) {
        if (own == null || file == null) return file;
        int start = file.startsWith("/") ? 1 : 0;
        int from = file.startsWith("assets/", start) ? start + 7 : file.startsWith("data/", start) ? start + 5 : -1;
        int end = from < 0 ? -1 : file.indexOf('/', from);
        String to = end < 0 ? null : own.get(file.substring(from, end));
        return to == null ? file : file.substring(0, from) + to + file.substring(end);
    }

    /** {@link Ids#namespace} of a legacy domain, in the modern game. */
    public static String namespace(String legacyDomain) {
        return own(Ids.namespace(legacyDomain));
    }

    /** The domain of a name as 1.12.2's {@code ResourceLocation} split it: "minecraft" without one, and for one of no or a single letter (":blocks/x"). */
    public static String domainOf(String name) {
        int colon = name.indexOf(':');
        return colon > 1 ? name.substring(0, colon) : "minecraft";
    }

    /** {@link Ids#modernModId} of a mod's name for itself, in the modern game. */
    public static String modernModId(String legacyId) {
        return own(Ids.modernModId(legacyId));
    }
}
