package org.kylepitcock.legacyconnector.loader;

import java.lang.reflect.Field;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.neoforged.neoforgespi.language.IModFileInfo;
import net.neoforged.neoforgespi.language.IModInfo;
import net.neoforged.neoforgespi.locating.IDependencyLocator;
import net.neoforged.neoforgespi.locating.IDiscoveryPipeline;
import net.neoforged.neoforgespi.locating.IModFile;
import net.neoforged.neoforgespi.locating.IOrderedProvider;
import net.neoforged.neoforgespi.locating.InvalidModFileException;
import net.neoforged.neoforgespi.locating.ModFileInfoParser;
import org.apache.maven.artifact.versioning.ArtifactVersion;
import org.apache.maven.artifact.versioning.InvalidVersionSpecificationException;
import org.apache.maven.artifact.versioning.VersionRange;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A NATIVE mod's version range or incompatibility rule whose target mod id is a mod this layer hosts does not apply as written: the range describes the
 * native builds of that mod (ModernFix's {@code jei [15.8,)}, Sodium's "incompatible with iceberg below 1.3.3", Cristel Lib's with Towns and Towers
 * 1.13.3 or older), not the legacy jar the layer runs under that id. Without this FML refused the whole pack ("modernfix only supports jei 15.8.0.11 or
 * above; currently jei is 9.7.2"). Here, after every mod file is known and before FML sorts and checks them:
 * <ul>
 *   <li>a required or optional dependency on a hosted id whose range leaves the hosted version out accepts any version (a required one still needs
 *   the mod present);</li>
 *   <li>an incompatible or discouraged rule on a hosted id whose range takes the hosted version in is dropped.</li>
 * </ul>
 * FML reads each mod list a second time in its first validation ({@code ModFile.identifyMods}); the native file's parser is wrapped so that copy is
 * relaxed too. Each relaxed rule is logged once at INFO (native mod, target, range, hosted version). Rules on ids no hosted mod provides, and mandatory presence,
 * are untouched.
 */
public final class HostedDependencyRules implements IDependencyLocator {
    private static final Logger LOG = LoggerFactory.getLogger("Legacy Connector");

    /** Any version: the range a relaxed dependency gets. */
    static final VersionRange ANY;

    static {
        try {
            ANY = VersionRange.createFromVersionSpec("0"); // a soft version: no restriction, any version is in
        } catch (InvalidVersionSpecificationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    /** After the other dependency locators (jar-in-jar), so the native mods they add are seen too. */
    @Override
    public int getPriority() {
        return IOrderedProvider.LOWEST_SYSTEM_PRIORITY - 1;
    }

    @Override
    public void scanMods(List<IModFile> loadedMods, IDiscoveryPipeline pipeline) {
        try {
            for (String line : apply(loadedMods)) LOG.info("Legacy Connector: {}", line);
        } catch (RuntimeException | LinkageError e) {
            // never stop discovery: FML then reports the rules as it would have
            LOG.warn("Legacy Connector: could not relax native mods' version rules on hosted mods: {}", e.toString());
        }
    }

    /** Relaxes the rules in place (the mods' dependency lists) and answers one report line per relaxed rule. */
    static List<String> apply(List<IModFile> mods) {
        Map<String, ArtifactVersion> hosted = new HashMap<>();
        for (IModFile file : mods) {
            if (!isHosted(file)) continue;
            for (IModInfo info : file.getModInfos()) hosted.put(info.getModId(), info.getVersion());
        }
        List<String> report = new ArrayList<>();
        if (hosted.isEmpty()) return report;
        Map<String, ArtifactVersion> frozen = Map.copyOf(hosted);
        for (IModFile file : mods) {
            if (isHosted(file)) continue;
            List<String> lines = relaxInfos(file.getModInfos(), frozen);
            if (lines.isEmpty()) continue;
            // FML parses the mods.toml again in its first validation (ModFile.identifyMods), after discovery: the file's parser relaxes that copy too
            if (!wrapParser(file, frozen)) lines.add("could not hook the mod list parser of " + file.getFileName() + "; FML may still apply the rules above");
            report.addAll(lines);
        }
        return report;
    }

    /** Relaxes the infos' rules in place; one line per relaxed rule. */
    static List<String> relaxInfos(List<IModInfo> infos, Map<String, ArtifactVersion> hosted) {
        List<String> report = new ArrayList<>();
        for (IModInfo info : infos) {
            List<String> lines = new ArrayList<>();
            List<IModInfo.ModVersion> relaxed = relax(info.getModId(), info.getDependencies(), hosted, lines);
            if (relaxed == null) continue;
            if (replaceDependencies(info, relaxed)) report.addAll(lines);
            else report.add("could not relax the rules of native mod " + info.getModId() + " on hosted mods (" + String.join("; ", lines) + ")");
        }
        return report;
    }

    /** Puts a parser around the file's own one that relaxes what it reads (silently: the rules were reported once already). */
    private static boolean wrapParser(IModFile file, Map<String, ArtifactVersion> hosted) {
        for (Class<?> c = file.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField("parser");
                if (!ModFileInfoParser.class.isAssignableFrom(f.getType())) return false;
                f.setAccessible(true);
                ModFileInfoParser original = (ModFileInfoParser) f.get(file);
                if (original == null || original instanceof RelaxingParser) return original != null;
                f.set(file, new RelaxingParser(original, hosted));
                return true;
            } catch (NoSuchFieldException e) {
                // a super class may hold it
            } catch (ReflectiveOperationException | RuntimeException e) {
                return false;
            }
        }
        return false;
    }

    /** The mod list parser of a native file whose rules on hosted mods are relaxed. */
    record RelaxingParser(ModFileInfoParser original, Map<String, ArtifactVersion> hosted) implements ModFileInfoParser {
        @Override
        public IModFileInfo build(IModFile file) throws InvalidModFileException {
            IModFileInfo info = original.build(file);
            if (info != null) relaxInfos(info.getMods(), hosted);
            return info;
        }
    }

    private static boolean isHosted(IModFile file) {
        var attributes = file.getDiscoveryAttributes();
        return attributes != null && attributes.locator() instanceof LegacyModLocator;
    }

    /**
     * The dependency list of native mod {@code owner} with its rules on hosted mods relaxed, or null when none needs it; {@code report} gets a line per
     * relaxed rule.
     */
    static List<IModInfo.ModVersion> relax(String owner, List<? extends IModInfo.ModVersion> deps, Map<String, ArtifactVersion> hosted, List<String> report) {
        List<IModInfo.ModVersion> out = new ArrayList<>(deps.size());
        boolean changed = false;
        for (IModInfo.ModVersion d : deps) {
            ArtifactVersion version = hosted.get(d.getModId());
            VersionRange range = d.getVersionRange();
            if (version == null) {
                out.add(d);
                continue;
            }
            boolean inRange = range == null || range.containsVersion(version);
            switch (d.getType()) {
                case REQUIRED, OPTIONAL -> {
                    if (!inRange) {
                        out.add(new Relaxed(d, ANY));
                        changed = true;
                        report.add("native mod " + owner + " asks for " + d.getModId() + " " + range + "; the hosted legacy " + d.getModId() + " " + version
                                + " is accepted (the range describes the native builds)");
                        continue;
                    }
                }
                case INCOMPATIBLE, DISCOURAGED -> {
                    if (inRange) {
                        changed = true;
                        report.add("native mod " + owner + " marks " + d.getModId() + " " + (range == null ? "(any)" : range) + " as "
                                + d.getType().name().toLowerCase(java.util.Locale.ROOT) + "; the rule is left out for the hosted legacy " + d.getModId()
                                + " " + version + " (the range describes the native builds)");
                        continue;
                    }
                }
            }
            out.add(d);
        }
        return changed ? List.copyOf(out) : null;
    }

    /** Puts {@code deps} in place of the mod's dependency list (FML keeps it in a final field of an immutable list). */
    private static boolean replaceDependencies(IModInfo info, List<IModInfo.ModVersion> deps) {
        for (Class<?> c = info.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField("dependencies");
                if (!List.class.isAssignableFrom(f.getType())) return false;
                f.setAccessible(true);
                f.set(info, deps);
                return true;
            } catch (NoSuchFieldException e) {
                // a super class may hold it
            } catch (ReflectiveOperationException | RuntimeException e) {
                return false;
            }
        }
        return false;
    }

    /** A dependency with another range; everything else as the mod declared it. */
    record Relaxed(IModInfo.ModVersion original, VersionRange range) implements IModInfo.ModVersion {
        @Override public String getModId() { return original.getModId(); }
        @Override public VersionRange getVersionRange() { return range; }
        @Override public IModInfo.DependencyType getType() { return original.getType(); }
        @Override public Optional<String> getReason() { return original.getReason(); }
        @Override public IModInfo.Ordering getOrdering() { return original.getOrdering(); }
        @Override public IModInfo.DependencySide getSide() { return original.getSide(); }
        @Override public void setOwner(IModInfo owner) { original.setOwner(owner); }
        @Override public IModInfo getOwner() { return original.getOwner(); }
        @Override public Optional<URL> getReferralURL() { return original.getReferralURL(); }
    }
}
