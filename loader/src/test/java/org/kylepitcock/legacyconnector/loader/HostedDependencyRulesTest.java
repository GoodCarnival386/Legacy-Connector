package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.neoforged.neoforgespi.language.IModInfo;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
import org.apache.maven.artifact.versioning.VersionRange;
import org.junit.jupiter.api.Test;

/** A native mod's version and incompatibility rules on a mod id the layer hosts (the ATM 7 pack with ModernFix and Sodium). */
class HostedDependencyRulesTest {
    record Dep(String getModId, VersionRange getVersionRange, IModInfo.DependencyType getType) implements IModInfo.ModVersion {
        @Override public Optional<String> getReason() { return Optional.empty(); }
        @Override public IModInfo.Ordering getOrdering() { return IModInfo.Ordering.NONE; }
        @Override public IModInfo.DependencySide getSide() { return IModInfo.DependencySide.BOTH; }
        @Override public void setOwner(IModInfo owner) { }
        @Override public IModInfo getOwner() { return null; }
        @Override public Optional<URL> getReferralURL() { return Optional.empty(); }
    }

    private static Dep dep(String id, String range, IModInfo.DependencyType type) throws Exception {
        return new Dep(id, VersionRange.createFromVersionSpec(range), type);
    }

    private static final Map<String, org.apache.maven.artifact.versioning.ArtifactVersion> HOSTED = Map.of(
            "jei", new DefaultArtifactVersion("9.7.2.1001"),
            "iceberg", new DefaultArtifactVersion("1.0.49"),
            "t_and_t", new DefaultArtifactVersion("1.13.3"));

    @Test
    void anOptionalRangeOnAHostedModAcceptsItsVersion() throws Exception {
        List<String> report = new ArrayList<>();
        Dep jei = dep("jei", "[15.8.0.11,)", IModInfo.DependencyType.OPTIONAL);
        Dep neo = dep("neoforge", "[21.1,)", IModInfo.DependencyType.REQUIRED);
        List<IModInfo.ModVersion> out = HostedDependencyRules.relax("modernfix", List.of(neo, jei), HOSTED, report);
        assertEquals(2, out.size());
        assertSame(neo, out.get(0));
        assertEquals(IModInfo.DependencyType.OPTIONAL, out.get(1).getType());
        assertTrue(out.get(1).getVersionRange().containsVersion(new DefaultArtifactVersion("9.7.2.1001")));
        assertEquals(1, report.size(), String.valueOf(report));
        assertTrue(report.get(0).contains("modernfix") && report.get(0).contains("jei") && report.get(0).contains("9.7.2.1001"), report.get(0));
    }

    @Test
    void aRequiredHostedModStaysRequired() throws Exception {
        List<IModInfo.ModVersion> out = HostedDependencyRules.relax("addon", List.of(dep("jei", "[15,)", IModInfo.DependencyType.REQUIRED)), HOSTED, new ArrayList<>());
        assertEquals(IModInfo.DependencyType.REQUIRED, out.get(0).getType());
        assertEquals("jei", out.get(0).getModId());
    }

    @Test
    void anIncompatibilityThatWouldFireOnTheHostedModIsLeftOut() throws Exception {
        List<String> report = new ArrayList<>();
        Dep iceberg = dep("iceberg", "(,1.3.3)", IModInfo.DependencyType.INCOMPATIBLE);
        Dep other = dep("optifine", "[0,)", IModInfo.DependencyType.INCOMPATIBLE);
        List<IModInfo.ModVersion> out = HostedDependencyRules.relax("sodium", List.of(iceberg, other), HOSTED, report);
        assertEquals(List.of(other), out);
        assertEquals(1, report.size());
        List<IModInfo.ModVersion> cristel = HostedDependencyRules.relax("cristellib",
                List.of(dep("t_and_t", "(,1.13.3]", IModInfo.DependencyType.INCOMPATIBLE)), HOSTED, new ArrayList<>());
        assertEquals(List.of(), cristel);
    }

    @Test
    void rulesThatHoldAsWrittenOrTargetNoHostedModAreUntouched() throws Exception {
        assertNull(HostedDependencyRules.relax("x", List.of(dep("jei", "[9,)", IModInfo.DependencyType.OPTIONAL),
                dep("iceberg", "(,1.0)", IModInfo.DependencyType.INCOMPATIBLE), dep("sodium", "[1,)", IModInfo.DependencyType.REQUIRED)), HOSTED, new ArrayList<>()));
    }

    @Test
    void theRelaxedRangeTakesAnyVersion() {
        for (String v : List.of("9.7.2.1001", "0", "1.18.2-1.1.5+5", "beta")) assertTrue(HostedDependencyRules.ANY.containsVersion(new DefaultArtifactVersion(v)), v);
    }
}
