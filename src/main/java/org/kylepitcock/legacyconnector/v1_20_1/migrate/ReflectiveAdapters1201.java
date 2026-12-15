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
            if (owner == net.neoforged.neoforge.registries.DeferredHolder.class && "empty".equals(name) && params.length == 0)
                return ReflectiveAdapters1201.class.getMethod("emptyHolder", Object.class);
            if (owner == net.neoforged.neoforge.registries.DeferredHolder.class && "updateReference".equals(name) && params.length == 1)
                return ReflectiveAdapters1201.class.getMethod("updateReference", Object.class, Object.class);
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
        return null;
    }

    private static final net.minecraft.resources.ResourceLocation EMPTY_ID = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("legacyconnector", "empty");

    /**
     * {@code RegistryObject.empty()} (Forge 1.20.1, private static; Registrate reads it reflectively for its empty entry): a holder of no registry that
     * never binds, so it reports itself absent ({@code isBound()} false) as Forge's empty object did.
     */
    public static net.neoforged.neoforge.registries.DeferredHolder<Object, Object> emptyHolder(Object ignoredReceiver) {
        return net.neoforged.neoforge.registries.DeferredHolder.create(net.minecraft.resources.ResourceKey.createRegistryKey(EMPTY_ID), EMPTY_ID);
    }

    /**
     * {@code RegistryObject.updateReference(IForgeRegistry)} and {@code updateReference(RegisterEvent)} (Forge 1.20.1, package-private; Registrate calls them
     * reflectively after registration): a NeoForge {@code DeferredHolder} looks its value up itself when it is first asked, so there is nothing to update.
     */
    public static void updateReference(Object holder, Object registryOrEvent) {}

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
        setConfigData(config, data, data instanceof FileConfig file ? file.getNioPath()
                : net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get().resolve(config.getFileName()));
    }

    /** {@link #setConfigData(ModConfig, CommentedConfig)} with the file the data is saved to ({@code null}: saving only fires the reloading event). */
    public static void setConfigData(ModConfig config, CommentedConfig data, Path path) {
        if (config == null || data == null) return;
        IConfigSpec spec = config.getSpec();
        IConfigSpec.ILoadedConfig loaded;
        try {
            loaded = (IConfigSpec.ILoadedConfig) loadedConfig().invoke(data, path, config);
        } catch (Throwable t) {
            throw new IllegalStateException("Cannot hand the config data of " + config.getFileName() + " to its spec", t);
        }
        try {
            // Forge's setConfigData replaced the config's data: getConfigData()/getLoadedConfig() answer the new data, as with FML's own loading
            loadedConfigSetter().invoke(config, loaded);
        } catch (Throwable t) {
            throw new IllegalStateException("Cannot hand the config data of " + config.getFileName() + " to its config", t);
        }
        if (!spec.isCorrect(data)) {
            spec.correct(data);
            loaded.save();
        }
        spec.acceptConfig(loaded);
    }

    private static volatile java.lang.invoke.MethodHandle loadedConfig;
    private static volatile java.lang.invoke.MethodHandle loadedConfigSetter;

    /** FML 4's package-private {@code ModConfig.loadedConfig} field (set by its tracker when it loads a file). */
    private static java.lang.invoke.MethodHandle loadedConfigSetter() throws ReflectiveOperationException {
        java.lang.invoke.MethodHandle handle = loadedConfigSetter;
        if (handle != null) return handle;
        Class<?> type = Class.forName("net.neoforged.fml.config.LoadedConfig", false, ModConfig.class.getClassLoader());
        handle = trustedLookup().findSetter(ModConfig.class, "loadedConfig", type);
        loadedConfigSetter = handle;
        return handle;
    }

    @SuppressWarnings({"deprecation", "removal"})
    private static java.lang.invoke.MethodHandles.Lookup trustedLookup() throws ReflectiveOperationException {
        java.lang.reflect.Field unsafeField = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        sun.misc.Unsafe unsafe = (sun.misc.Unsafe) unsafeField.get(null);
        java.lang.reflect.Field implField = java.lang.invoke.MethodHandles.Lookup.class.getDeclaredField("IMPL_LOOKUP");
        return (java.lang.invoke.MethodHandles.Lookup) unsafe.getObject(unsafe.staticFieldBase(implField), unsafe.staticFieldOffset(implField));
    }

    /** FML 4's {@code LoadedConfig(CommentedConfig, Path, ModConfig)} (package-private; the only {@code ILoadedConfig} a spec accepts: the interface is sealed). */
    private static java.lang.invoke.MethodHandle loadedConfig() throws ReflectiveOperationException {
        java.lang.invoke.MethodHandle handle = loadedConfig;
        if (handle != null) return handle;
        java.lang.invoke.MethodHandles.Lookup trusted = trustedLookup();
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
