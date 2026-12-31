package org.kylebeep.legacyconnector.v1_20_1;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.kylebeep.legacyconnector.util.LegacyCallers;

/**
 * While the mods still register their content, a mod going through the blocks or items of the game sees the {@code minecraft:} ones its own version
 * had. A mod that makes something for each of them (a variant of every full block) made it for the host's newer ones too, with no model or texture
 * of its own for them: they did not exist when it was built. Lookups by name answer as before, and so does every walk after registration (tabs,
 * recipes, tags, screens): there the newer blocks are part of the game like any other.
 *
 * <p>The names come from the game's client jars ({@code tools/gen_added_since.py}).
 */
public final class RegistrationWalk1201 {
    private RegistrationWalk1201() {}

    /** The versions there is a list for, oldest first. A version between two has the next list's answer, which leaves out no more than it should. */
    private static final String[] LISTS = {"1.16.5", "1.18.2", "1.19.2", "1.20.1"};

    private static volatile boolean registering = true;
    /** The version of the legacy jar that is asking, empty for none; tests replace it. */
    static Supplier<String> caller = LegacyCallers::callerWrittenFor;

    private static final Map<String, Set<String>> ADDED = new ConcurrentHashMap<>();

    /** The mods' registration is over (common setup starts). */
    public static void registrationOver() {
        registering = false;
    }

    static void mcc$reopen() {
        registering = true;
    }

    /**
     * What a walk of the registry {@code key} leaves out for the code asking now, or null for nothing. A stack walk while the mods register blocks
     * or items, a field read otherwise.
     */
    public static Predicate<ResourceLocation> hidden(ResourceKey<?> key) {
        if (!registering) return null;
        String kind = (Object) key == Registries.BLOCK ? "block " : (Object) key == Registries.ITEM ? "item " : null;
        if (kind == null) return null;
        String list = listFor(caller.get());
        if (list == null) return null;
        Set<String> added = ADDED.computeIfAbsent(list, RegistrationWalk1201::load);
        return id -> id != null && "minecraft".equals(id.getNamespace()) && added.contains(kind + id.getPath());
    }

    /** The list of the oldest version that is not older than {@code version}, null for a newer one or none. */
    static String listFor(String version) {
        if (version == null || version.isEmpty()) return null;
        for (String list : LISTS) if (compare(version, list) <= 0) return list;
        return null;
    }

    private static int compare(String a, String b) {
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int c = Integer.compare(i < x.length ? number(x[i]) : 0, i < y.length ? number(y[i]) : 0);
            if (c != 0) return c;
        }
        return 0;
    }

    private static int number(String part) {
        try {
            return Integer.parseInt(part);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static Set<String> load(String version) {
        String path = "/legacyconnector/registry/added-since-" + version + ".txt";
        try (InputStream in = RegistrationWalk1201.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("Missing " + path);
            Set<String> out = new HashSet<>();
            new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)).lines().filter(l -> !l.startsWith("#")).forEach(out::add);
            return out;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
