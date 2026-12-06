package org.kylepitcock.legacyconnector.loader.compat;

import java.util.List;
import org.kylepitcock.legacyconnector.loader.LibraryBridges.Bridge;

/** Library bridges whose runtime lives under the runtime's compat/ packages (see LibraryBridges for what a bridge is). */
public final class CompatBridges {
    private CompatBridges() {}

    public static final List<Bridge> KNOWN = List.of(
            // Forestry 4.x's API (1.7.10 bee, machine and backpack addons: Gendustry, Magic Bees, ...) runs on Forestry Community Edition:
            // legacy species, effects, flowers and mutations become modern Forestry content, machine recipes modern recipes (runtime
            // compat/forestry). Forestry CE's own API is also forestry.api, so the legacy one is relocated; a legacy Forestry jar is not loaded.
            new Bridge("Forestry", "forestry/api/", "forestry", "forestry"));
}
