package org.kylebeep.legacyconnector.compat.jdk;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.Charset;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.util.Map;
import java.util.jar.JarFile;
import java.util.zip.ZipFile;
import org.kylebeep.legacyconnector.core.TranslatedJars;

/**
 * Legacy code opening a hosted mod's file by path ({@code ModFile.getFilePath()}, {@code IModFile.getFilePath()},
 * {@code SecureJar.getPrimaryPath()}, a {@code CodeSource} location) as a zip. With the class-only cache that file is the translated jar, which
 * holds only what the translation wrote; the mod's unchanged files are served from the user's jar. These stand in for
 * {@code FileSystems.newFileSystem}, {@code new ZipFile} and {@code new JarFile} (loader {@code JavaCompatRedirects} and the 1.20.1 tables'
 * {@code java/} rows) and open such a file as the game reads it ({@link TranslatedJars}): Patchouli 1.16 walking every mod's
 * {@code data/<id>/patchouli_books}. Any other file opens as before. A jar whose own code reads its own file stays whole anyway
 * ({@code OverlayJars.findsOwnJar}); this is for libraries reading other mods' files.
 */
public final class ModJarFiles {
    private ModJarFiles() {}

    // FileSystems.newFileSystem

    public static FileSystem newFileSystem(Path path) throws IOException {
        FileSystem view = TranslatedJars.unionView(path);
        return opened(view != null ? view : FileSystems.newFileSystem(path), path);
    }

    public static FileSystem newFileSystem(Path path, ClassLoader loader) throws IOException {
        FileSystem view = TranslatedJars.unionView(path);
        return opened(view != null ? view : FileSystems.newFileSystem(path, loader), path);
    }

    public static FileSystem newFileSystem(Path path, Map<String, ?> env) throws IOException {
        FileSystem view = TranslatedJars.unionView(path);
        return opened(view != null ? view : FileSystems.newFileSystem(path, env), path);
    }

    public static FileSystem newFileSystem(Path path, Map<String, ?> env, ClassLoader loader) throws IOException {
        FileSystem view = TranslatedJars.unionView(path);
        return opened(view != null ? view : FileSystems.newFileSystem(path, env, loader), path);
    }

    public static FileSystem newFileSystem(URI uri, Map<String, ?> env) throws IOException {
        Path jar = jarOf(uri);
        FileSystem view = jar == null ? null : TranslatedJars.unionView(jar);
        return opened(view != null ? view : FileSystems.newFileSystem(uri, env), jar);
    }

    public static FileSystem newFileSystem(URI uri, Map<String, ?> env, ClassLoader loader) throws IOException {
        Path jar = jarOf(uri);
        FileSystem view = jar == null ? null : TranslatedJars.unionView(jar);
        return opened(view != null ? view : FileSystems.newFileSystem(uri, env, loader), jar);
    }

    /** The jar the user installed, by the filesystem legacy code opened of its translation. */
    private static final Map<FileSystem, Path> INSTALLED = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    private static FileSystem opened(FileSystem view, Path jar) {
        Path installed = installed(jar);
        if (installed != null) INSTALLED.put(view, installed);
        return view;
    }

    /** The jar the user installed when {@code jar} is its translation (whole or class-only), else null. */
    private static Path installed(Path jar) {
        if (jar == null) return null;
        Path original = TranslatedJars.originalOf(jar);
        if (original != null) return original;
        try {
            var mod = ResourceCompat.recordOf(jar.toUri().toURL());
            original = mod == null ? null : mod.originalFile();
            return original == null || original.toAbsolutePath().normalize().equals(jar.toAbsolutePath().normalize()) ? null : original;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /**
     * {@code FileSystem.getPath}: a mod names its files as it shipped them, and the translation gave its assets the modern names (lower case). A
     * path that is not there answers the installed jar's own, so a folder that is copied out keeps its files' names
     * (Chocolate Quest's {@code assets/cqrepoured/defaultConfigs}).
     */
    public static Path getPath(FileSystem fs, String first, String... more) {
        Path path = fs.getPath(first, more);
        Path installed = INSTALLED.get(fs);
        if (installed == null || java.nio.file.Files.exists(path)) return path;
        try {
            Path own = TranslatedJars.fileSystem(installed).getPath(first, more);
            return java.nio.file.Files.exists(own) ? own : path;
        } catch (IOException | RuntimeException e) {
            return path;
        }
    }

    /** {@code ZipFile.getEntry} by the name the mod shipped the file under: the entry the translation made of it. */
    public static java.util.zip.ZipEntry getEntry(ZipFile zip, String name) {
        java.util.zip.ZipEntry entry = zip.getEntry(name);
        String now = entry != null || name == null ? null : ResourceCompat.lowerAssets(name);
        return now == null || installed(Path.of(zip.getName())) == null ? entry : zip.getEntry(now);
    }

    /** The same call on a variable of the type {@code JarFile}. */
    public static java.util.zip.ZipEntry getEntry(JarFile jar, String name) {
        return getEntry((ZipFile) jar, name);
    }

    public static java.util.jar.JarEntry getJarEntry(JarFile jar, String name) {
        java.util.jar.JarEntry entry = jar.getJarEntry(name);
        String now = entry != null || name == null ? null : ResourceCompat.lowerAssets(name);
        return now == null || installed(Path.of(jar.getName())) == null ? entry : jar.getJarEntry(now);
    }

    /** The file of a {@code jar:file:...!/} URI, or null. */
    static Path jarOf(URI uri) {
        if (uri == null || !"jar".equalsIgnoreCase(uri.getScheme())) return null;
        String inner = uri.getRawSchemeSpecificPart();
        int bang = inner.indexOf("!/");
        if (bang >= 0) inner = inner.substring(0, bang);
        try {
            URI file = new URI(inner);
            return "file".equalsIgnoreCase(file.getScheme()) ? Path.of(file) : null;
        } catch (Exception e) {
            return null;
        }
    }

    // new ZipFile(...)

    public static ZipFile zipFile(String name) throws IOException {
        return zipFile(new File(name));
    }

    public static ZipFile zipFile(File file) throws IOException {
        return TranslatedJars.open(file);
    }

    public static ZipFile zipFile(File file, int mode) throws IOException {
        return mode == ZipFile.OPEN_READ && TranslatedJars.originalOf(file.toPath()) != null ? TranslatedJars.open(file) : new ZipFile(file, mode);
    }

    public static ZipFile zipFile(String name, Charset charset) throws IOException {
        return zipFile(new File(name), charset);
    }

    public static ZipFile zipFile(File file, Charset charset) throws IOException {
        return TranslatedJars.originalOf(file.toPath()) != null ? TranslatedJars.open(file) : new ZipFile(file, charset);
    }

    public static ZipFile zipFile(File file, int mode, Charset charset) throws IOException {
        return mode == ZipFile.OPEN_READ && TranslatedJars.originalOf(file.toPath()) != null ? TranslatedJars.open(file) : new ZipFile(file, mode, charset);
    }

    // new JarFile(...)

    /** {@code JarURLConnection.getJarFile()}: a mod that lists its own folder through the connection of that folder's URL. */
    public static JarFile getJarFile(java.net.JarURLConnection connection) throws IOException {
        JarFile jar = connection.getJarFile();
        return TranslatedJars.originalOf(Path.of(jar.getName())) == null ? jar : TranslatedJars.openJar(Path.of(jar.getName()), true);
    }

    // a name goes through java.io.File as JarFile(String) did: legacy code passes a URL's path ("/C:/Users/..." on Windows: Applied
    // Energistics 2 listing its recipe files), which File reads as C:\Users\... and Path.of rejects
    public static JarFile jarFile(String name) throws IOException {
        return TranslatedJars.openJar(new File(name).toPath(), true);
    }

    public static JarFile jarFile(String name, boolean verify) throws IOException {
        return TranslatedJars.openJar(new File(name).toPath(), verify);
    }

    public static JarFile jarFile(File file) throws IOException {
        return TranslatedJars.openJar(file.toPath(), true);
    }

    public static JarFile jarFile(File file, boolean verify) throws IOException {
        return TranslatedJars.openJar(file.toPath(), verify);
    }

    public static JarFile jarFile(File file, boolean verify, int mode) throws IOException {
        return mode == ZipFile.OPEN_READ && TranslatedJars.originalOf(file.toPath()) != null ? TranslatedJars.openJar(file.toPath(), verify)
                : new JarFile(file, verify, mode);
    }

    public static JarFile jarFile(File file, boolean verify, int mode, Runtime.Version version) throws IOException {
        return mode == ZipFile.OPEN_READ && TranslatedJars.originalOf(file.toPath()) != null ? TranslatedJars.openJar(file.toPath(), verify)
                : new JarFile(file, verify, mode, version);
    }
}
