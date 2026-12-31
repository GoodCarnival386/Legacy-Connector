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
    /** The scan the class names come from: hardly a mod asks for them, and those of a large pack took as much memory as the scan itself. */
    private java.util.function.Supplier<java.util.stream.Stream<String>> mcc$scanned;

    private final File classPathRoot;
    private final ContainerType sourceType;
    private final boolean classpath;
    private final boolean isMinecraft;

    public ModCandidate(File modContainer) {
        this(modContainer, modContainer, modContainer != null && modContainer.isDirectory() ? ContainerType.DIR : ContainerType.JAR);
    }

    public ModCandidate(File classPathRoot, File modContainer, ContainerType sourceType) {
        this(classPathRoot, modContainer, sourceType, false, false);
    }

    public ModCandidate(File classPathRoot, File modContainer, ContainerType sourceType, boolean isMinecraft, boolean classpath) {
        this.classPathRoot = classPathRoot;
        this.modContainer = modContainer;
        this.sourceType = sourceType;
        this.isMinecraft = isMinecraft;
        this.classpath = classpath;
    }

    public File getClassPathRoot() {
        return classPathRoot;
    }

    public ContainerType getSourceType() {
        return sourceType;
    }

    /** The mods of the file ({@link ContainerType#findMods}). */
    public List<ModContainer> explore(ASMDataTable table) {
        mcc$table = table;
        return sourceType.findMods(this, table);
    }

    /** Notes a class file of the candidate by its path ({@code a/b/C.class}). */
    public void addClassEntry(String name) {
        String internalName = name.substring(0, name.lastIndexOf('.'));
        classList.add(internalName);
        mcc$addPackage(internalName);
    }

    /** The classes of a scan (internal names): their packages now, the names when {@link #getClassList} asks. */
    void mcc$scanned(java.util.function.Supplier<java.util.stream.Stream<String>> names) {
        mcc$scanned = names;
        names.get().forEach(this::mcc$addPackage);
    }

    private void mcc$addPackage(String internalName) {
        int slash = internalName.lastIndexOf('/');
        if (slash > 0) {
            String pkg = internalName.substring(0, slash).replace('/', '.');
            if (packagesSeen.add(pkg)) packages.add(pkg);
        }
    }

    public File getModContainer() {
        return modContainer;
    }

    public synchronized Set<String> getClassList() {
        if (mcc$scanned != null) {
            mcc$scanned.get().forEach(classList::add);
            mcc$scanned = null;
        }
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
        return classpath;
    }

    public boolean isMinecraftJar() {
        return isMinecraft;
    }

    /** Phantom: the mods of the file ({@link #getContainedMods}): the layer has explored every file before a mod runs. */
    @Deprecated
    private List<ModContainer> mods;
    /** Phantom: the class table the file was explored with ({@link #mcc$get$table}). */
    @Deprecated
    private ASMDataTable table;
    private ASMDataTable mcc$table;

    public static List<ModContainer> mcc$get$mods(ModCandidate c) {
        return c.getContainedMods();
    }

    public static void mcc$set$mods(ModCandidate c, List<ModContainer> value) {
    }

    public static ASMDataTable mcc$get$table(ModCandidate c) {
        return c.mcc$table != null ? c.mcc$table : ASMDataTable.mcc$get();
    }

    public static void mcc$set$table(ModCandidate c, ASMDataTable value) {
        c.mcc$table = value;
    }
}
