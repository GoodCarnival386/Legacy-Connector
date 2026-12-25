package org.kylebeep.legacyconnector.compat.jdk;

import java.io.File;
import java.io.FileFilter;
import java.io.FilenameFilter;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Listings of the game's mods folder by mods up to 1.6.4: the jars of their version's folder in it stand in the list as if they lay in the mods folder itself,
 * where such mods expect each other (calls redirected by the loader's {@code ModsFolderListing}). Every other folder is listed as it is. {@code list} gives
 * those jars as {@code <version>/<name>}, which {@code new File(mods, name)} finds. Names no game class.
 */
public final class ModsFolder {
    private ModsFolder() {}

    public static File[] listFiles(File dir, String version) {
        return add(dir, dir.listFiles(), version, f -> true);
    }

    public static File[] listFiles(File dir, FilenameFilter filter, String version) {
        return add(dir, dir.listFiles(filter), version, f -> filter == null || filter.accept(f.getParentFile(), f.getName()));
    }

    public static File[] listFiles(File dir, FileFilter filter, String version) {
        return add(dir, dir.listFiles(filter), version, filter == null ? f -> true : filter);
    }

    public static String[] list(File dir, String version) {
        return list(dir, null, version);
    }

    public static String[] list(File dir, FilenameFilter filter, String version) {
        String[] own = dir.list(filter);
        if (own == null || versionFolder(dir, version) == null) return own;
        File[] files = new File[own.length];
        for (int i = 0; i < own.length; i++) files[i] = new File(dir, own[i]);
        File[] all = add(dir, files, version, f -> filter == null || filter.accept(f.getParentFile(), f.getName()));
        String[] out = java.util.Arrays.copyOf(own, all.length);
        for (int i = own.length; i < all.length; i++) out[i] = version + "/" + all[i].getName();
        return out;
    }

    private static File versionFolder(File dir, String version) {
        if (!dir.getAbsoluteFile().toPath().normalize().endsWith("mods")) return null;
        File folder = new File(dir, version);
        return folder.isDirectory() ? folder : null;
    }

    private static File[] add(File dir, File[] own, String version, FileFilter wanted) {
        File folder = own == null ? null : versionFolder(dir, version);
        File[] jars = folder == null ? null : folder.listFiles();
        if (jars == null) return own;
        Map<String, File> more = new TreeMap<>(); // sorted, as Windows and macOS list a folder
        for (File jar : jars) {
            String name = jar.getName().toLowerCase(Locale.ROOT);
            if ((name.endsWith(".jar") || name.endsWith(".zip") || name.endsWith(".litemod")) && jar.isFile() && wanted.accept(jar)) more.put(jar.getName(), jar);
        }
        for (File f : own) more.remove(f.getName());
        File[] out = java.util.Arrays.copyOf(own, own.length + more.size());
        int i = own.length;
        for (File jar : more.values()) out[i++] = jar;
        return out;
    }
}
