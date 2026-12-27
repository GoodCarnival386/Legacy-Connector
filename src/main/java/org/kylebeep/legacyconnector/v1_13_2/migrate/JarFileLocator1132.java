package org.kylebeep.legacyconnector.v1_13_2.migrate;

/** 1.13's {@code AbstractJarFileLocator}, the base of a mod's own {@link ModLocator1132}. */
public abstract class JarFileLocator1132 implements ModLocator1132 {
    protected final java.util.Map<Object, Object> modJars = new java.util.HashMap<>();

    protected java.nio.file.FileSystem createFileSystem(net.neoforged.fml.loading.moddiscovery.ModFile file) {
        throw new UnsupportedOperationException("a 1.13 jar locator: FML finds jars itself");
    }
}
