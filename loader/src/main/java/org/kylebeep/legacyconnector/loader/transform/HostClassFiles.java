package org.kylebeep.legacyconnector.loader.transform;

import java.net.URL;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/**
 * The running game's class loader as the coremods' loaders see it, with a quick no for class files it cannot have. Those loaders ask their parent first,
 * as LaunchWrapper's did, and a mod's class is never there; but the game's module loader answers "not there" only after looking through the files of
 * every module, which cost more than all the transformers together in a set whose coremod reads each class's supertypes.
 *
 * <p>A class file lies in a package of its module. For a name whose package no module has, in this layer or the ones below it, the game's loader ends at the
 * JDK's platform loader, so only that is asked. The launcher's class path is never looked at: it can hold the unpatched game, whose classes no coremod may be
 * given. Every other name goes to the parent as before.</p>
 */
final class HostClassFiles extends ClassLoader {
    private final Set<String> packages;
    private final ClassLoader jdk;

    private HostClassFiles(ClassLoader parent, Set<String> packages, ClassLoader jdk) {
        super("legacyconnector-host-class-files", parent);
        this.packages = packages;
        this.jdk = jdk;
    }

    /** {@code parent} itself where the layer is not known (a test, a tool). */
    static ClassLoader of(ClassLoader parent, ModuleLayer layer) {
        return layer == null || layer == ModuleLayer.boot() ? parent : new HostClassFiles(parent, packages(layer), ClassLoader.getPlatformClassLoader());
    }

    /** For tests: the packages the parent's modules have. */
    static ClassLoader of(ClassLoader parent, Set<String> packages, ClassLoader jdk) {
        return new HostClassFiles(parent, packages, jdk);
    }

    /** The packages of all modules of the layer and of every layer under it, the JDK's included. */
    static Set<String> packages(ModuleLayer layer) {
        Set<String> out = new HashSet<>();
        Set<ModuleLayer> seen = new HashSet<>();
        Deque<ModuleLayer> todo = new ArrayDeque<>();
        todo.add(layer);
        todo.add(ModuleLayer.boot());
        while (!todo.isEmpty()) {
            ModuleLayer l = todo.pop();
            if (!seen.add(l)) continue;
            for (Module m : l.modules()) {
                out.addAll(m.getPackages());
                out.addAll(m.getDescriptor().packages());
            }
            todo.addAll(l.parents());
        }
        return out;
    }

    @Override
    public URL getResource(String name) {
        int slash = name.lastIndexOf('/');
        if (slash > 0 && name.endsWith(".class") && name.charAt(0) != '/' && !name.startsWith("META-INF/") && !packages.contains(name.substring(0, slash).replace('/', '.')))
            return jdk.getResource(name);
        return super.getResource(name);
    }
}
