package org.kylebeep.legacyconnector.v1_20_1.migrate;

/** What a selection list of up to 1.20.4 could leave out; every list has it ({@code AbstractSelectionListLookLegacy1201Mixin}). */
public interface LegacyListLook {
    void legacyconnector$renderBackground(boolean render);

    void legacyconnector$renderTopAndBottom(boolean render);

    void legacyconnector$renderSelection(boolean render);
}
