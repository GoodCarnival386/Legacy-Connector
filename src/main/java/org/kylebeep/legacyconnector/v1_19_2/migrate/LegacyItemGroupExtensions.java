package org.kylebeep.legacyconnector.v1_19_2.migrate;

/**
 * Fabric API's internal {@code ItemGroupExtensions}, which Fabric mods up to 1.19.2 cast a vanilla item group to: they grow the array of tabs
 * before they make their own at its last index.
 */
public interface LegacyItemGroupExtensions {
    void fabric_expandArray();
}
