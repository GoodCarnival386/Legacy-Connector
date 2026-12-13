package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.ConfigFormat;
import com.electronwill.nightconfig.core.file.FileConfig;
import com.electronwill.nightconfig.core.io.WritingMode;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.fml.config.ModConfig;

/**
 * Stand-ins for Forge 1.20.1 members that translated mods look up by REFLECTION ({@code ObfuscationReflectionHelper.findMethod}) and that NeoForge 1.21.1
 * no longer has. The lookup ({@link Round7Compat#findMethod}) hands out one of these static methods; the mod's {@code Method.invoke(receiver, args)} (routed
 * to {@code ForgeApi1201.methodInvoke}) calls it with the receiver as the first argument. Each stand-in takes the old receiver type first.
 *
 * <p>Known use: libraries that load their common config during mod construction, before FML 4 loads common configs ({@code ModConfig.setConfigData} and
 * {@code ConfigFileTypeHandler.setupConfigFile}, read reflectively by Zeta and similar config helpers).
 */
public final class ReflectiveAdapters1201 {
    private ReflectiveAdapters1201() {}

    /** The stand-in for a reflective lookup, or null when the member has none (the normal lookup runs). */
    public static Method find(Class<?> owner, String name, Class<?>... params) {
        try {
            if (owner == ModConfig.class && "setConfigData".equals(name) && params.length == 1 && params[0] == CommentedConfig.class)
                return ReflectiveAdapters1201.class.getMethod("setConfigData", ModConfig.class, CommentedConfig.class);
            if (owner == legacyconnector.v1_20_1.net.minecraftforge.fml.config.ConfigFileTypeHandler.class && "setupConfigFile".equals(name) && params.length == 3
                    && params[0] == ModConfig.class && params[1] == Path.class && params[2] == ConfigFormat.class)
                return ReflectiveAdapters1201.class.getMethod("setupConfigFile", legacyconnector.v1_20_1.net.minecraftforge.fml.config.ConfigFileTypeHandler.class,
                        ModConfig.class, Path.class, ConfigFormat.class);
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
        return null;
    }

    /** Whether a method came from {@link #find}: it is called with the receiver as its first argument. */
    public static boolean isAdapter(Method method) {
        return method.getDeclaringClass() == ReflectiveAdapters1201.class;
    }

    /**
     * {@code ModConfig.setConfigData(CommentedConfig)} (Forge 1.20.1, package-private): the data a mod read itself becomes the spec's loaded config, so its
     * values can be read at once; FML 4 replaces it with its own copy when it loads the config type later. Values the spec does not accept are corrected
     * and saved, as Forge's {@code ModConfig.setConfigData} did through the spec.
     */
    public static void setConfigData(ModConfig config, CommentedConfig data) {
        if (config == null || data == null) return;
        IConfigSpec spec = config.getSpec();
        Path path = data instanceof FileConfig file ? file.getNioPath()
                : net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get().resolve(config.getFileName());
        IConfigSpec.ILoadedConfig loaded;
        try {
            loaded = (IConfigSpec.ILoadedConfig) loadedConfig().invoke(data, path, config);
        } catch (Throwable t) {
            throw new IllegalStateException("Cannot hand the config data of " + config.getFileName() + " to its spec", t);
        }
        if (!spec.isCorrect(data)) {
            spec.correct(data);
            loaded.save();
        }
        spec.acceptConfig(loaded);
    }

    private static volatile java.lang.invoke.MethodHandle loadedConfig;

    /** FML 4's {@code LoadedConfig(CommentedConfig, Path, ModConfig)} (package-private; the only {@code ILoadedConfig} a spec accepts: the interface is sealed). */
    @SuppressWarnings({"deprecation", "removal"})
    private static java.lang.invoke.MethodHandle loadedConfig() throws ReflectiveOperationException {
        java.lang.invoke.MethodHandle handle = loadedConfig;
        if (handle != null) return handle;
        java.lang.reflect.Field unsafeField = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        sun.misc.Unsafe unsafe = (sun.misc.Unsafe) unsafeField.get(null);
        java.lang.reflect.Field implField = java.lang.invoke.MethodHandles.Lookup.class.getDeclaredField("IMPL_LOOKUP");
        java.lang.invoke.MethodHandles.Lookup trusted = (java.lang.invoke.MethodHandles.Lookup) unsafe.getObject(unsafe.staticFieldBase(implField),
                unsafe.staticFieldOffset(implField));
        Class<?> type = Class.forName("net.neoforged.fml.config.LoadedConfig", false, ModConfig.class.getClassLoader());
        handle = trusted.findConstructor(type, java.lang.invoke.MethodType.methodType(void.class, CommentedConfig.class, Path.class, ModConfig.class));
        loadedConfig = handle;
        return handle;
    }

    /**
     * {@code ConfigFileTypeHandler.setupConfigFile(ModConfig, Path, ConfigFormat)} (Forge 1.20.1, the file-not-found action of a config file): writes the
     * spec's defaults to the missing file and answers true (the file exists now).
     */
    public static boolean setupConfigFile(legacyconnector.v1_20_1.net.minecraftforge.fml.config.ConfigFileTypeHandler handler, ModConfig config, Path file,
            ConfigFormat<?> format) throws java.io.IOException {
        if (file.getParent() != null) Files.createDirectories(file.getParent());
        CommentedConfig defaults = (CommentedConfig) format.createConfig();
        config.getSpec().correct(defaults);
        format.createWriter().write(defaults, file, WritingMode.REPLACE);
        return true;
    }
}
