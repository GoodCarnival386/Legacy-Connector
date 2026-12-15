package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which translated mod (a 1.20.1 jar, or an older one hosted through the 1.20.1 pipeline) owns a class or a stack frame. Native NeoForge mods are never
 * an answer: only the mods the loader translated ({@link org.kylepitcock.legacyconnector.v1_20_1.Forge1201Runtime#modIds}) count. FML gives every mod jar its own module; its name is what a stack frame prints between the
 * class loader and the version ({@code TRANSFORMER/modid@1.0/pkg.Class.method}). The module name is mapped to the FML mod id of the jar when the mod list
 * can say, else the module name itself is the answer.
 */
public final class ModOwners1201 {
    private static final Map<String, String> MODULE_TO_MOD = new ConcurrentHashMap<>();

    private ModOwners1201() {}

    /** The mod id owning {@code cls}, or null for the JDK, the game, NeoForge and the layer's own classes. */
    public static String of(Class<?> cls) {
        if (cls == null) return null;
        Module m = cls.getModule();
        if (m == null || !m.isNamed()) return null;
        return ofModule(m.getName(), cls.getName());
    }

    /** The mod id for a frame of a stack trace, or null when the frame is not translated mod code. */
    public static String of(StackTraceElement frame) {
        if (frame == null) return null;
        String module = frame.getModuleName();
        String loader = frame.getClassLoaderName();
        if (module == null || loader == null || !loader.equals("TRANSFORMER")) return null;
        return ofModule(module, frame.getClassName());
    }

    /** The first translated mod found on the stack of {@code t} or of its causes (innermost cause first), or null. */
    public static String of(Throwable t) {
        Throwable c = t;
        String found = null;
        for (int i = 0; c != null && i < 16; i++, c = c.getCause() == c ? null : c.getCause()) {
            for (StackTraceElement f : c.getStackTrace()) {
                String mod = of(f);
                if (mod != null) {
                    found = mod; // the innermost throwable's mod wins (later iterations overwrite)
                    break;
                }
            }
        }
        return found;
    }

    private static String ofModule(String module, String className) {
        String id = moduleMod(module);
        // FML gives native NeoForge mods modules on the same class loader: only a translated mod is an answer
        return id != null && org.kylepitcock.legacyconnector.v1_20_1.Forge1201Runtime.modIds().contains(id) ? id : null;
    }

    private static String moduleMod(String module) {
        if (module == null || isHost(module)) return null;
        String cached = MODULE_TO_MOD.get(module);
        if (cached != null) return cached;
        String id = module;
        try {
            for (String modId : org.kylepitcock.legacyconnector.v1_20_1.Forge1201Runtime.modIds()) {
                var container = net.neoforged.fml.ModList.get().getModContainerById(modId);
                if (container.isPresent() && container.get().getModInfo().getOwningFile().getFile().getSecureJar().name().equals(module)) {
                    id = modId;
                    break;
                }
            }
        } catch (RuntimeException | LinkageError ignored) {
            return module; // the mod list is not ready: do not cache
        }
        MODULE_TO_MOD.put(module, id);
        return id;
    }

    private static boolean isHost(String module) {
        return module.equals("minecraft") || module.equals("neoforge") || module.startsWith("java.") || module.startsWith("jdk.")
                || module.equals("legacyconnector") || module.startsWith("cpw.") || module.startsWith("net.neoforged") || module.startsWith("org.spongepowered");
    }
}
