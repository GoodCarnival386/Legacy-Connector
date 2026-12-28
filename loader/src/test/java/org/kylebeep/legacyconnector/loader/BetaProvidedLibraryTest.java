package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The jar of a Beta library the layer provides is left out; a mod that brings a copy of the library along is not. */
class BetaProvidedLibraryTest {
    private static final Set<String> LIBRARY = Set.of("SAPI", "DimensionBase", "PlayerBase", "Loc", "mod_SAPI");

    @Test
    void theLibrarysOwnJarIsLeftOut() {
        assertEquals("ShockAhPI", BetaJars.providedLibrary(LIBRARY, List.of("SAPI")));
    }

    @Test
    void aModStays() {
        assertNull(BetaJars.providedLibrary(LIBRARY, List.of("SAPI", "Own")));
        assertNull(BetaJars.providedLibrary(Set.of("PlayerBase", "mod_Own"), List.of("Own")));
        assertNull(BetaJars.providedLibrary(Set.of(), List.of()));
    }
}
