package org.kylebeep.legacyconnector.originalcheck;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.mapping.BetaMappings;
import org.kylebeep.legacyconnector.loader.mapping.McpMappings;
import org.kylebeep.legacyconnector.loader.transform.CoremodHookScan;
import org.kylebeep.legacyconnector.loader.transform.ForgeBinPatches;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;

/**
 * The classes of an official old client jar under the names the shim uses (obfuscated to SRG to MCP; Beta 1.7.3 by the loader's own table), in a world of their own: a {@code net.minecraft} class
 * comes from that jar or not at all, never from the modern game; libraries (Guava, Gson, ...) are the host's. Everything stays in memory.
 */
final class OriginalClasses extends ClassLoader {
    private final Map<String, byte[]> jar;
    private final Map<String, String> obfuscated = new HashMap<>();
    private final Remapper names;
    private final Path file;
    private final boolean beta;

    OriginalClasses(Path clientJar, LegacyVersion version) throws IOException {
        super("original-" + version.id(), OriginalClasses.class.getClassLoader());
        file = clientJar;
        beta = version == LegacyVersion.VB1_7_3;
        if (beta) {
            jar = classesOf(clientJar);
            names = betaNames();
            for (String name : jar.keySet()) obfuscated.put(names.map(name).replace('/', '.'), name);
            return;
        }
        CoremodHookScan.OldClasses old = CoremodHookScan.oldClasses(clientJar, version.id(), ForgeBinPatches.NONE);
        McpMappings mcp = McpMappings.forVersion(version);
        Remapper srg = old.srg();
        jar = old.classes();
        for (String name : jar.keySet()) obfuscated.put(srg.map(name).replace('/', '.'), name);
        // two members of one class may have got the same MCP name: the second keeps its SRG name
        Set<String> kept = new HashSet<>();
        for (Map.Entry<String, byte[]> e : jar.entrySet()) {
            Set<String> taken = new HashSet<>();
            new ClassReader(e.getValue()).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override
                public FieldVisitor visitField(int access, String name, String desc, String signature, Object value) {
                    String id = srg.mapFieldName(e.getKey(), name, desc);
                    if (!taken.add(mcp.field(id) + desc)) kept.add(id);
                    return null;
                }

                @Override
                public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                    String id = srg.mapMethodName(e.getKey(), name, desc);
                    if (!taken.add(mcp.method(id) + desc)) kept.add(id);
                    return null;
                }
            }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        names = new Remapper() {
            @Override
            public String map(String name) {
                return srg.map(name);
            }

            @Override
            public String mapFieldName(String owner, String name, String desc) {
                String id = srg.mapFieldName(owner, name, desc);
                return kept.contains(id) ? id : mcp.field(id);
            }

            @Override
            public String mapMethodName(String owner, String name, String desc) {
                String id = srg.mapMethodName(owner, name, desc);
                return kept.contains(id) ? id : mcp.method(id);
            }
        };
    }

    private static Map<String, byte[]> classesOf(Path clientJar) throws IOException {
        Map<String, byte[]> out = new HashMap<>();
        try (ZipFile zip = new ZipFile(clientJar.toFile())) {
            for (var e : java.util.Collections.list(zip.entries())) {
                if (!e.getName().endsWith(".class")) continue;
                try (var in = zip.getInputStream(e)) {
                    out.put(e.getName().substring(0, e.getName().length() - 6), in.readAllBytes());
                }
            }
        }
        return out;
    }

    /** Beta has no SRG names: a member is named by its class and its types, as the loader does it for a mod. */
    private static Remapper betaNames() {
        BetaMappings.Names table = BetaMappings.get().side(BetaMappings.Side.CLIENT);
        return new Remapper() {
            @Override
            public String map(String name) {
                return table.classes.getOrDefault(name, name);
            }

            @Override
            public String mapFieldName(String owner, String name, String desc) {
                String named = table.resolveField(owner, name, desc);
                return named == null ? name : named;
            }

            @Override
            public String mapMethodName(String owner, String name, String desc) {
                String named = table.resolveMethod(owner, name, desc);
                return named == null ? name : named;
            }
        };
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        if (!name.startsWith("net.minecraft.")) return super.loadClass(name, resolve);
        synchronized (getClassLoadingLock(name)) {
            Class<?> c = findLoadedClass(name);
            return c != null ? c : findClass(name);
        }
    }

    /** The recipes are read as files. */
    @Override
    public java.net.URL getResource(String name) {
        if (!name.startsWith("assets/")) return super.getResource(name);
        try (ZipFile zip = new ZipFile(file.toFile())) {
            return zip.getEntry(name) == null ? null : java.net.URI.create("jar:" + file.toAbsolutePath().toUri() + "!/" + name).toURL();
        } catch (IOException e) {
            return null;
        }
    }

    /** The game's own texts and tables come from its jar as well. */
    @Override
    public java.io.InputStream getResourceAsStream(String name) {
        // Beta has them at the root of its jar
        if (!name.startsWith("assets/minecraft/") && !(beta && !name.endsWith(".class"))) return super.getResourceAsStream(name);
        try (ZipFile zip = new ZipFile(file.toFile())) {
            ZipEntry e = zip.getEntry(name);
            if (e == null) return null;
            try (var in = zip.getInputStream(e)) {
                return new java.io.ByteArrayInputStream(in.readAllBytes());
            }
        } catch (IOException e) {
            return null;
        }
    }

    @Override
    protected Class<?> findClass(String name) throws ClassNotFoundException {
        String obf = obfuscated.get(name);
        if (obf == null) throw new ClassNotFoundException(name);
        ClassWriter w = new ClassWriter(0);
        new ClassReader(jar.get(obf)).accept(new ClassRemapper(w, names), 0);
        byte[] b = w.toByteArray();
        return defineClass(name, b, 0, b.length);
    }
}
