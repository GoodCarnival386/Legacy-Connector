package org.kylebeep.legacyconnector.v1_7_10.bridge;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import legacyconnector.v1_7_10.net.minecraft.launchwrapper.IClassTransformer;
import legacyconnector.v1_7_10.net.minecraft.launchwrapper.Launch;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * What a coremod's class transformer learns from the classes it sees. LaunchWrapper gave it every class when the class was loaded, and some coremods only
 * read there: a transformer notes the {@code @SubscribeEvent} methods of the classes its mod found by an annotation, and the mod registers them right
 * after loading each class through FML's {@code ModClassLoader}. The transformers' changes are made before the translation, in another class loader, so the
 * statics such a mod reads in the game stayed empty and none of those handlers was ever called. A class a mod loads through that loader is therefore shown
 * to the transformers of that mod's own jar, once; what they return is not used (the class is loaded, with their changes from the translation).
 */
public final class LoadedClassTransformers {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/CoreMods");
    private static final StackWalker CALLERS = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);
    private static final Set<String> SHOWN = ConcurrentHashMap.newKeySet();

    private LoadedClassTransformers() {}

    /** Called by the {@code ModClassLoader} with each class it hands out. */
    public static void loaded(Class<?> loaded) {
        List<IClassTransformer> all = Launch.classLoader == null ? List.of() : Launch.classLoader.getTransformers();
        if (all.isEmpty() || !ofAMod(loaded.getName())) return;
        Class<?> caller = CALLERS.walk(frames -> frames.map(StackWalker.StackFrame::getDeclaringClass)
                // (a translated mod's Class.forName goes through the layer's own, ReflectionCompat)
                .filter(c -> c != LoadedClassTransformers.class && !c.getName().startsWith("org.kylebeep.legacyconnector.compat.jdk.") && !c.getName().startsWith("java.") && !c.getName().startsWith("jdk.")
                        && !ClassLoader.class.isAssignableFrom(c)).findFirst().orElse(null));
        if (caller != null) show(loaded, List.copyOf(all).stream().filter(t -> sameJar(t.getClass(), caller)).toList());
    }

    /** Minecraft's, FML's and the libraries' classes are not what the coremod saw in 1.7.10. */
    static boolean ofAMod(String name) {
        return !name.startsWith("legacyconnector") && !name.startsWith("org.kylebeep.legacyconnector.") && !name.startsWith("net.minecraft.")
                && !name.startsWith("net.neoforged.") && !name.startsWith("com.mojang.") && !name.startsWith("java.") && !name.startsWith("javax.");
    }

    private static boolean sameJar(Class<?> a, Class<?> b) {
        return a.getClassLoader() == b.getClassLoader() && a.getModule() == b.getModule();
    }

    static void show(Class<?> loaded, List<IClassTransformer> transformers) {
        byte[] bytes = null;
        for (IClassTransformer t : transformers) {
            if (!SHOWN.add(System.identityHashCode(t) + " " + loaded.getName())) continue;
            try {
                if (bytes == null && (bytes = bytes(loaded)) == null) return;
                t.transform(loaded.getName(), loaded.getName(), bytes.clone());
            } catch (IOException | RuntimeException | LinkageError e) {
                LOG.debug("Class transformer {} failed on the loaded class {}: {}", t.getClass().getName(), loaded.getName(), e.toString());
            }
        }
    }

    private static byte[] bytes(Class<?> c) throws IOException {
        String file = c.getName().substring(c.getName().lastIndexOf('.') + 1) + ".class";
        try (InputStream in = c.getResourceAsStream(file)) {
            return in == null ? null : in.readAllBytes();
        }
    }
}
