package org.kylebeep.legacyconnector.loader.transform;

import java.util.Map;
import java.util.function.Supplier;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.SetAnswers1201;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;

/**
 * What this launch answers to the questions in the dependency files of cached 1.7.10 and 1.12.2 translations ({@link TranslationDeps}).
 *
 * <p>Unlike the 1.20.1 answers these are not read off the jars' file lists: legacy coremods change the classes of every jar, and a coremod is code that can
 * look at anything (list the mods folder, keep what it saw of one class for the next). So nothing is assumed about it. When the set changed, the jars are read
 * and the coremods run over their classes as for a translation, and the answers are about what came out: {@link #SELF} is the jar's own classes as they go
 * into its translation, {@code peer} a class of another jar as a translation sees it. What is saved is the translation of the jars for which all that is as it
 * was. A launch with the set of the entry asks none of this.</p>
 */
public final class SetAnswersHosted {
    /** The jar's own classes after everything that is done to them before their translation, and what the set decided about the jar. */
    static final String SELF = "self";
    static final String MOD = "mod", PRESENT = "present-mod", ELSEWHERE = "other-version-class", CROSS_OWNER = "cross-owner", CROSS_CLASS = "cross-class",
            CROSS_ANY = "cross-any", CROSS_IMPLEMENTED = "cross-implemented", LIBRARIES = "modern-libraries", COREMOD_ADDED = "coremod-added", MIXINS = "mixin-decisions";

    private final LegacyJarTransformer transformer;
    private final LegacyVersion version;
    private final Supplier<Map<String, ClassInfo>> set;

    /** @param set the scanned classes of the version's jars ({@code LegacyModLocator.scanPeers}); asked at the first question */
    public SetAnswersHosted(LegacyJarTransformer transformer, LegacyVersion version, Supplier<Map<String, ClassInfo>> set) {
        this.transformer = transformer;
        this.version = version;
        this.set = set;
    }

    /** The versions whose translations are kept per jar this way. The older ones walk the whole set to find their obfuscated names. */
    public static boolean covers(LegacyVersion version) {
        return version == LegacyVersion.V1_7_10 || version == LegacyVersion.V1_12_2;
    }

    /** The answers for the translation of {@code jar}. */
    public TranslationDeps.Answers of(LegacyJar jar) {
        return (kind, question) -> {
            Map<String, ClassInfo> classes = set.get();
            String ofSet = SetView.of(classes).answer(kind, question);
            if (ofSet != null) return ofSet;
            String own = transformer.answer(jar, version, kind, question);
            return own != null ? own : SetAnswers1201.launch(kind, question);
        };
    }
}
