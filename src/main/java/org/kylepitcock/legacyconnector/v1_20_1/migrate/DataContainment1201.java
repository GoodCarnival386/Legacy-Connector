package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.kylepitcock.legacyconnector.core.flags.Flags;
import org.kylepitcock.legacyconnector.core.problems.LegacyProblems;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Containment of bad data pack registry entries that come from translated 1.20.1 mods. In 1.21.1 ONE entry of a registry (a damage type, a biome, a
 * placed feature...) that does not decode fails the whole registry load: the world cannot be created, or opens in safe mode. 1.20.1 read much of this
 * data more leniently, so an entry the converter could not fix must not take the world down with it.
 *
 * <p>Strategy (drop, never substitute): an element of a legacy mod's pack that fails to decode is left out and recorded; when the load then still
 * fails because other elements reference the missing one (unbound values at freeze), every element of a legacy pack whose JSON names a missing id
 * is left out as well, repeatedly, and the load runs again (bounded). Only packs of translated 1.20.1 mods are touched; the data of native mods,
 * vanilla and the user's data packs keep the vanilla behaviour (the load still fails for them). Every dropped element is logged once and recorded
 * for the mod under {@link LegacyProblems.Kind#DROPPED_DATA}, so reports arrive pre-diagnosed.
 */
public final class DataContainment1201 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/DataContainment");
    private static final Pattern KEY = Pattern.compile("ResourceKey\\[([a-z0-9_.:/-]+) / ([a-z0-9_.:/-]+)]");
    /** Elements dropped so far: "registry|id" to the reason. Survives the retries of one load (and later loads, as the data is the same). */
    private static final Map<String, String> DROPPED = new ConcurrentHashMap<>();
    private static volatile Set<String> legacyPacks;
    /** The error map of the last failed registry load, as logged by {@code RegistryDataLoader.logErrors}. */
    public static final ThreadLocal<Map<ResourceKey<?>, Exception>> LAST_ERRORS = new ThreadLocal<>();

    private DataContainment1201() {}

    /** True when the pack id is the resource pack of a translated 1.20.1 mod ({@code mod/<id>}). */
    /** The id of the layer's generated server data pack ({@code GeneratedPack}). */
    static final String GENERATED_DATA_PACK = "legacyconnector_legacy_data";

    public static boolean legacyPack(String sourcePackId) {
        if (sourcePackId == null) return false;
        // the layer's generated data pack holds only legacy content (worldgen objects legacy mods registered in code, written as data): one of its
        // files that names a left-out entry is left out with it
        if (sourcePackId.equals(GENERATED_DATA_PACK)) return true;
        if (!sourcePackId.startsWith("mod/")) return false;
        Set<String> ids = legacyPacks;
        if (ids == null) {
            ids = new HashSet<>();
            for (String id : Flags.FORGE1201_MODS.get("").split(",")) if (!id.isBlank()) ids.add("mod/" + id.strip().toLowerCase(Locale.ROOT));
            legacyPacks = ids;
        }
        return ids.contains(sourcePackId.toLowerCase(Locale.ROOT));
    }

    public static boolean dropped(ResourceKey<?> key) {
        return !DROPPED.isEmpty() && DROPPED.containsKey(id(key));
    }

    private static String id(ResourceKey<?> key) {
        return key.registry() + "|" + key.location();
    }

    /** A legacy element failed to decode: leave it out. Returns false (caller rethrows) when the resource is not from a legacy pack. */
    public static boolean drop(ResourceKey<?> key, Resource resource, Throwable why) {
        if (!legacyPack(resource.sourcePackId())) return false;
        String reason = root(why);
        if (DROPPED.putIfAbsent(id(key), reason) == null) record(key, reason);
        return true;
    }

    private static String root(Throwable t) {
        Throwable c = t;
        while (c.getCause() != null && c.getCause() != c) c = c.getCause();
        String m = String.valueOf(c.getMessage() == null ? c.toString() : c.getMessage()).replaceAll("\\s+", " ");
        return m.length() > 160 ? m.substring(0, 160) : m;
    }

    private static void record(ResourceKey<?> key, String reason) {
        String folder = key.registry().getPath();
        LOG.warn("Legacy Connector: left out data pack entry {} of {} that Minecraft 1.21.1 cannot load ({}); the rest of the registry loads without it", key.location(), folder, reason);
        LegacyProblems.record(LegacyProblems.Kind.DROPPED_DATA, key.location().getNamespace(), folder + "/" + key.location(), reason);
    }

    /**
     * After a failed load: add every legacy element that names an id that is unbound or dropped to the dropped set, to a fixpoint. Returns true when
     * something new was dropped, so that loading again can succeed.
     */
    public static boolean prepareRetry(ResourceManager rm, List<RegistryDataLoader.RegistryData<?>> registries) {
        Map<ResourceKey<?>, Exception> errors = LAST_ERRORS.get();
        LAST_ERRORS.remove();
        if (errors == null) return false;
        Set<String> missing = new HashSet<>();
        for (var d : DROPPED.keySet()) missing.add(d.substring(d.indexOf('|') + 1));
        for (var e : errors.entrySet()) missing.addAll(unboundIds(String.valueOf(e.getValue().getMessage())));
        if (missing.isEmpty()) return false;
        record Entry(ResourceKey<?> key, String text) {}
        List<Entry> candidates = new ArrayList<>();
        for (var rd : registries) {
            FileToIdConverter conv = FileToIdConverter.json(Registries.elementsDirPath(rd.key()));
            for (var res : conv.listMatchingResources(rm).entrySet()) {
                if (!legacyPack(res.getValue().sourcePackId())) continue;
                ResourceKey<?> key = ResourceKey.create((ResourceKey) rd.key(), conv.fileToId(res.getKey()));
                if (DROPPED.containsKey(id(key))) continue;
                try (Reader r = res.getValue().openAsReader()) {
                    java.io.StringWriter w = new java.io.StringWriter();
                    r.transferTo(w);
                    candidates.add(new Entry(key, w.toString()));
                } catch (Exception ignored) {
                    // unreadable: the loader reports it as it did
                }
            }
        }
        boolean any = false;
        boolean grew = true;
        while (grew) {
            grew = false;
            for (var it = candidates.iterator(); it.hasNext(); ) {
                Entry c = it.next();
                String hit = names(c.text, missing);
                if (hit == null) continue;
                it.remove();
                DROPPED.put(id(c.key), "references " + hit + ", which is left out");
                record(c.key, "references " + hit + ", which is left out");
                missing.add(c.key.location().toString());
                grew = true;
                any = true;
            }
        }
        return any;
    }

    /**
     * The ids an "Unbound values in registry ResourceKey[root / reg]: [...]" message lists, or none for another message. 1.21.1 lists plain ids
     * ({@code [ns:a, ns:b]}); older forms list {@code ResourceKey[reg / ns:id]}: both are read.
     */
    public static List<String> unboundIds(String message) {
        List<String> out = new ArrayList<>();
        if (message == null || !message.startsWith("Unbound values")) return out;
        int start = message.indexOf("]: [");
        if (start < 0) return out;
        String list = message.substring(start + 4);
        int end = list.lastIndexOf(']');
        if (end >= 0) list = list.substring(0, end);
        Matcher m = KEY.matcher(list);
        boolean keys = false;
        while (m.find()) {
            out.add(m.group(2));
            keys = true;
        }
        if (keys) return out;
        for (String part : list.split(",")) {
            String id = part.strip();
            if (id.indexOf(':') > 0 && id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")) out.add(id);
        }
        return out;
    }

    /** The first missing id the JSON text names as a string value ({@code "ns:path"}; ids of the minecraft namespace also unprefixed or as {@code #tag}), else null. */
    private static String names(String json, Set<String> missing) {
        for (String id : missing) {
            if (json.contains("\"" + id + "\"")) return id;
            if (id.startsWith("minecraft:") && json.contains("\"" + id.substring(10) + "\"")) return id;
        }
        return null;
    }

    private static final Set<String> COUNTED_OPTIONAL = ConcurrentHashMap.newKeySet();

    /**
     * After a successful load: an optional entry of a legacy pack's tag that names nothing in the loaded registry is skipped silently by 1.21.1; it is
     * counted on the tag's mod ({@code dropped_data}, once per entry), so a converted tag whose entries never came to exist (structures a mod registers in
     * code, not translated) still shows as a loss.
     */
    public static void countUnresolvedOptionalTagEntries(ResourceManager rm, net.minecraft.core.RegistryAccess access, List<RegistryDataLoader.RegistryData<?>> registries) {
        try {
            for (var rd : registries) {
                var registry = access.registry(rd.key()).orElse(null);
                if (registry == null) continue;
                FileToIdConverter conv = FileToIdConverter.json(Registries.tagsDirPath(rd.key()));
                for (var res : conv.listMatchingResources(rm).entrySet()) {
                    if (!legacyPack(res.getValue().sourcePackId())) continue;
                    ResourceLocation tag = conv.fileToId(res.getKey());
                    String text;
                    try (Reader r = res.getValue().openAsReader()) {
                        java.io.StringWriter w = new java.io.StringWriter();
                        r.transferTo(w);
                        text = w.toString();
                    } catch (Exception e) {
                        continue;
                    }
                    for (String id : optionalElementIds(text)) {
                        ResourceLocation loc = ResourceLocation.tryParse(id);
                        if (loc == null || registry.containsKey(loc)) continue;
                        String subject = "tags/" + rd.key().location().getPath() + "/" + tag + " -> " + id;
                        if (!COUNTED_OPTIONAL.add(subject)) continue;
                        LegacyProblems.record(LegacyProblems.Kind.DROPPED_DATA, tag.getNamespace(), subject,
                                "optional tag entry names " + id + ", which does not exist (left out of the tag)");
                    }
                }
            }
        } catch (RuntimeException e) {
            LOG.debug("Legacy Connector: counting unresolved optional tag entries failed", e);
        }
    }

    /**
     * A tag file of a legacy pack that 1.21.1's {@code TagLoader.load} could not read ("Couldn't read tag list {} from {} in data pack {}", the tag is
     * skipped, e.g. a custom entry kind of a 1.18.2 library): counted on the mod whose file it is ({@code dropped_data}, once per file), not only logged.
     * {@code args} are the logger's arguments: tag id, file, pack id, exception. Returns them unchanged.
     */
    public static Object[] countUnreadableTag(Object[] args) {
        try {
            if (args == null || args.length < 3 || !(args[2] instanceof String pack) || !legacyPack(pack)) return args;
            String file = String.valueOf(args[1]);
            if (!COUNTED_OPTIONAL.add("unreadable " + file)) return args;
            String mod = pack.startsWith("mod/") ? pack.substring(4) : args[0] instanceof ResourceLocation tag ? tag.getNamespace() : pack;
            String why = args.length > 3 && args[3] instanceof Throwable t ? root(t) : "unreadable";
            LegacyProblems.record(LegacyProblems.Kind.DROPPED_DATA, mod, file, "tag file left out (1.21.1 cannot read it): " + why);
        } catch (RuntimeException e) {
            LOG.debug("Legacy Connector: counting an unreadable tag failed", e);
        }
        return args;
    }

    /** The element ids (not {@code #tags}) a tag file lists as {@code {"id": ..., "required": false}}. */
    public static List<String> optionalElementIds(String json) {
        List<String> out = new ArrayList<>();
        var root = com.google.gson.JsonParser.parseString(json);
        if (!root.isJsonObject() || !root.getAsJsonObject().has("values") || !root.getAsJsonObject().get("values").isJsonArray()) return out;
        for (var v : root.getAsJsonObject().getAsJsonArray("values")) {
            if (!v.isJsonObject()) continue;
            var o = v.getAsJsonObject();
            if (!o.has("id") || !o.has("required") || o.get("required").getAsBoolean()) continue;
            String id = o.get("id").getAsString();
            if (!id.startsWith("#")) out.add(id);
        }
        return out;
    }

    public static Map<String, String> droppedForTest() {
        return new HashMap<>(DROPPED);
    }
}
