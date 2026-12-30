package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

/** FMLModContainer.bindMetadata: the lists of mcmod.info stand in for the annotation's dependencies when the file asks for it. */
class McModInfoDependenciesTest {
    private static LegacyModDecl with(String info, boolean overrides) {
        LegacyModDecl decl = new LegacyModDecl();
        decl.legacyId = "example";
        decl.dependencies = "required-after:library;after:other";
        decl.overridesMetadata = overrides;
        LegacyJarInspector.applyMcModInfo(decl, JsonParser.parseString(info).getAsJsonObject());
        return decl;
    }

    @Test
    void theFilesListsReplaceTheAnnotations() {
        assertEquals(";required-after:needed;after:first;before:later",
                with("{\"useDependencyInformation\":true,\"requiredMods\":[\"needed\"],\"dependencies\":[\"first\"],\"dependants\":[\"later\"]}", false).dependencies);
        assertEquals("", with("{\"useDependencyInformation\":true}", false).dependencies);
    }

    @Test
    void theAnnotationCountsOtherwise() {
        String own = "required-after:library;after:other";
        assertEquals(own, with("{\"requiredMods\":[\"needed\"]}", false).dependencies);
        assertEquals(own, with("{\"useDependencyInformation\":false,\"requiredMods\":[\"needed\"]}", false).dependencies);
        assertEquals(own, with("{\"useDependencyInformation\":true,\"requiredMods\":[\"needed\"]}", true).dependencies, "useMetadata = false");
    }
}
