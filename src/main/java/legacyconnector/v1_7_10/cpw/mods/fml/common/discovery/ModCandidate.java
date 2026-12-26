package legacyconnector.v1_7_10.cpw.mods.fml.common.discovery;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import legacyconnector.v1_7_10.cpw.mods.fml.common.Loader;
import legacyconnector.v1_7_10.cpw.mods.fml.common.ModContainer;

/** One mod file as FML's discovery saw it: its classes (internal names), packages and mods. */
public class ModCandidate {
    private final File modContainer;
    private final Set<String> classList = new LinkedHashSet<>();
    private final List<String> packages = new ArrayList<>();
    private final Set<String> packagesSeen = new java.util.HashSet<>();

    public ModCandidate(File modContainer) {
        this.modContainer = modContainer;
    }

    void mcc$addClass(String internalName) {
        classList.add(internalName);
        int slash = internalName.lastIndexOf('/');
        if (slash > 0) {
            String pkg = internalName.substring(0, slash).replace('/', '.');
            if (packagesSeen.add(pkg)) packages.add(pkg);
        }
    }

    public File getModContainer() {
        return modContainer;
    }

    public Set<String> getClassList() {
        return classList;
    }

    public List<String> getContainedPackages() {
        return packages;
    }

    public List<ModContainer> getContainedMods() {
        List<ModContainer> out = new ArrayList<>();
        if (modContainer == null) return out;
        for (ModContainer c : Loader.instance().getActiveModList()) {
            // the scan read the translated jar; the container names the one the user installed
            if (modContainer.equals(c.getSource())
                    || c instanceof org.kylebeep.legacyconnector.v1_7_10.LegacyModContainer1710 l && modContainer.equals(l.record().sourceFile().toFile())) out.add(c);
        }
        return out;
    }

    public boolean isClasspath() {
        return false;
    }

    public boolean isMinecraftJar() {
        return false;
    }
}
