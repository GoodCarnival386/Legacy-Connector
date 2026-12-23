package org.kylepitcock.legacyconnector.loader.fabric;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;

/**
 * The code of the installed Minecraft 1.21.1 (as data, no class is loaded): Mojang's own classes and those NeoForge patched. Sinytra Connector compares the
 * same two when it adapts a mixin. Without the files (a development launch) nothing is known, and nothing is concluded.
 */
public final class GameCode implements AutoCloseable {
    public static final GameCode NONE = new GameCode(null, null);
    private final Path clean, patched;
    private ZipFile cleanZip, patchedZip;
    private final Map<String, ClassNode> cleanClasses = new HashMap<>(), hostClasses = new HashMap<>();

    /** @param patched a jar with the classes NeoForge changed (it may hold all of them); a class it lacks is Mojang's */
    public GameCode(Path clean, Path patched) {
        this.clean = clean;
        this.patched = patched;
    }

    /** The jars of a production launch, where NeoForge's installer put them; {@link #NONE} when they are not there. */
    static GameCode installed() {
        try {
            String libraries = System.getProperty("libraryDirectory");
            if (libraries == null) return NONE;
            Class<?> fml = Class.forName("net.neoforged.fml.loading.FMLLoader");
            String side = "CLIENT".equals(String.valueOf(fml.getMethod("getDist").invoke(null))) ? "client" : "server";
            Object info = fml.getMethod("versionInfo").invoke(null);
            String mc = (String) info.getClass().getMethod("mcAndNeoFormVersion").invoke(info);
            String neo = (String) info.getClass().getMethod("neoForgeVersion").invoke(info);
            Path clean = Path.of(libraries, "net", "minecraft", side, mc, side + "-" + mc + "-srg.jar");
            Path patched = Path.of(libraries, "net", "neoforged", "neoforge", neo, "neoforge-" + neo + "-" + side + ".jar");
            return Files.isRegularFile(clean) && Files.isRegularFile(patched) ? new GameCode(clean, patched) : NONE;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            return NONE;
        }
    }

    boolean known() {
        return clean != null && patched != null;
    }

    /** What a cached translation depends on: the versions and the side, which the file names hold. */
    String id() {
        return known() ? clean.getFileName() + "|" + patched.getFileName() : "-";
    }

    /** Mojang's class, null when there is none. */
    synchronized ClassNode clean(String name) {
        return cleanClasses.computeIfAbsent(name, n -> read(cleanZip(), n));
    }

    /** The class the game runs: NeoForge's patched one, else Mojang's. */
    synchronized ClassNode host(String name) {
        ClassNode known = hostClasses.computeIfAbsent(name, n -> read(patchedZip(), n));
        return known != null ? known : clean(name);
    }

    private ZipFile cleanZip() {
        return cleanZip != null ? cleanZip : (cleanZip = open(clean));
    }

    private ZipFile patchedZip() {
        return patchedZip != null ? patchedZip : (patchedZip = open(patched));
    }

    private static ZipFile open(Path jar) {
        try {
            return new ZipFile(jar.toFile());
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static ClassNode read(ZipFile zip, String name) {
        ZipEntry e = zip.getEntry(name + ".class");
        if (e == null) return null;
        try (InputStream in = zip.getInputStream(e)) {
            ClassNode n = new ClassNode();
            new ClassReader(in.readAllBytes()).accept(n, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return n;
        } catch (IOException ex) {
            throw new java.io.UncheckedIOException(ex);
        }
    }

    @Override
    public void close() throws IOException {
        if (cleanZip != null) cleanZip.close();
        if (patchedZip != null) patchedZip.close();
        cleanZip = patchedZip = null;
    }
}
