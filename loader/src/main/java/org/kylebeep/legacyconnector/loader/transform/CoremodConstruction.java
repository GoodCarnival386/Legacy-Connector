package org.kylebeep.legacyconnector.loader.transform;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipFile;

/**
 * The construction event of a coremod's mod container. FML sent it before it loaded the first mod class, with the annotations of every jar in the mods
 * folder; a container tells the coremod's class transformer there which classes to work on (LambdaLib 2: every class with its {@code @RegistryMod}, which
 * gets a handler for each lifecycle event). Without it such a transformer changes nothing. Only a container that asks for the annotations hears the event
 * here: any other handler sets up things of the running game, where the runtime sends the event again.
 */
final class CoremodConstruction {
    private static final String EVENT = "net.minecraftforge.fml.common.event.FMLConstructionEvent";
    private static final String DISCOVERY = "net.minecraftforge.fml.common.discovery.";

    private CoremodConstruction() {}

    /** The container's own Guava handlers of the construction event, when its class reads the event's annotation table. */
    static List<Method> handlers(Class<?> container) throws IOException {
        List<Method> out = new ArrayList<>();
        for (Class<?> c = container; c != null && c != Object.class && !c.getName().startsWith("net.minecraftforge."); c = c.getSuperclass()) {
            if (!readsAnnotations(c)) continue;
            for (Method m : c.getDeclaredMethods()) {
                if (m.getParameterCount() != 1 || !m.getParameterTypes()[0].getName().equals(EVENT)) continue;
                for (var a : m.getAnnotations()) {
                    if (!a.annotationType().getName().equals("com.google.common.eventbus.Subscribe")) continue;
                    m.setAccessible(true);
                    out.add(m);
                }
            }
        }
        return out;
    }

    private static boolean readsAnnotations(Class<?> c) throws IOException {
        try (InputStream in = c.getClassLoader() == null ? null : c.getClassLoader().getResourceAsStream(c.getName().replace('.', '/') + ".class")) {
            return in != null && new String(in.readAllBytes(), java.nio.charset.StandardCharsets.ISO_8859_1).contains("getASMHarvestedData");
        }
    }

    /** FML's annotation table of the jars, made of the classes {@code loader} serves for it. */
    static Object table(List<Path> jars, ClassLoader loader) throws ReflectiveOperationException {
        Class<?> tableType = Class.forName(DISCOVERY + "ASMDataTable", true, loader);
        Class<?> candidateType = Class.forName(DISCOVERY + "ModCandidate", true, loader);
        Class<?> parserType = Class.forName(DISCOVERY + "asm.ASMModParser", true, loader);
        Object table = tableType.getConstructor().newInstance();
        var parse = parserType.getConstructor(InputStream.class);
        Method send = parserType.getMethod("sendToTable", tableType, candidateType);
        for (Path jar : jars) {
            Object candidate = candidateType.getConstructor(File.class).newInstance(jar.toFile());
            try (ZipFile zip = new ZipFile(jar.toFile())) {
                var entries = zip.entries();
                while (entries.hasMoreElements()) {
                    var entry = entries.nextElement();
                    if (!entry.getName().endsWith(".class") || entry.getName().startsWith("META-INF/")) continue;
                    try (InputStream in = zip.getInputStream(entry)) {
                        send.invoke(parse.newInstance(in), table, candidate);
                    } catch (java.lang.reflect.InvocationTargetException | IOException e) {
                        // a class file nothing can read has no annotations to list
                    }
                }
            } catch (IOException e) {
                // not a readable jar
            }
        }
        return table;
    }

    /** Sends the event to the handlers {@link #handlers} found. */
    static void send(Object container, List<Method> handlers, Object table) throws Throwable {
        for (Method m : handlers) {
            Object event = m.getParameterTypes()[0].getConstructor(Object[].class).newInstance((Object) new Object[] {null, table, null});
            try {
                m.invoke(container, event);
            } catch (java.lang.reflect.InvocationTargetException e) {
                throw e.getCause() == null ? e : e.getCause();
            }
        }
    }
}
