package org.kylebeep.legacyconnector.compat.betterconfig;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The BetterConfig library (1.12.2) writes and reads the config file of a mod's {@code @BetterConfig} classes from two calls its coremod puts into Forge's loader:
 * {@code initBetterConfig} in {@code FMLCommonHandler.beginLoading} and {@code registerConfigs} in {@code FMLModContainer.constructMod}, right before Forge's own
 * {@code ConfigManager.sync}. Neither method runs here, so no such mod had a config file and all stayed at the defaults. These are the same calls into the
 * library's own classes. The library's config screens are not covered.
 */
public final class BetterConfigs1122 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Config1122");
    static final String ANNOTATION = "meldexun.betterconfig.api.BetterConfig";
    static final String MANAGER = "meldexun.betterconfig.ConfigManager";
    static final String INIT = "meldexun.betterconfig.asm.patches.FMLCommonHandlerPatch$Hook";

    private static boolean started;

    private BetterConfigs1122() {}

    /** Registers and syncs a mod's config classes; does nothing for a mod that has none. */
    public static void sync(String modid, net.neoforged.neoforgespi.language.ModFileScanData scan, ClassLoader loader) {
        if (scan == null) return;
        List<String> classes = new ArrayList<>();
        for (var a : scan.getAnnotations()) if (a.annotationType().getClassName().equals(ANNOTATION)) classes.add(a.clazz().getClassName());
        sync(modid, classes, loader);
    }

    static synchronized void sync(String modid, List<String> classes, ClassLoader loader) {
        if (classes.isEmpty()) return;
        try {
            Class<?> manager = Class.forName(MANAGER, true, loader);
            if (!started) {
                started = true;
                call(Class.forName(INIT, true, loader), "initBetterConfig");
            }
            for (String name : classes) call(manager, "register", Class.forName(name, true, loader));
            call(manager, "sync", modid);
        } catch (InvocationTargetException e) {
            LOG.warn("{}: its config file could not be read or written", modid, e.getCause());
        } catch (ReflectiveOperationException | LinkageError e) {
            LOG.warn("{}: its config classes could not be registered: {}", modid, e.toString());
        }
    }

    private static void call(Class<?> owner, String method) throws ReflectiveOperationException {
        owner.getMethod(method).invoke(null);
    }

    private static <T> void call(Class<?> owner, String method, T argument) throws ReflectiveOperationException {
        owner.getMethod(method, argument.getClass()).invoke(null, argument);
    }
}
