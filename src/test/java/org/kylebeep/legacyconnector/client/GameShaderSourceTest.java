package org.kylebeep.legacyconnector.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceProvider;
import org.junit.jupiter.api.Test;

/** The text of a game shader that is compiled past what mods changed in it. */
class GameShaderSourceTest {
    private static final String FOG = "#version 150\n\nvec4 linear_fog(vec4 inColor, float vertexDistance, float fogStart, float fogEnd, vec4 fogColor) {\n"
            + "    if (vertexDistance <= fogStart) {\n        return inColor;\n    }\n    return fogColor;\n}\n";

    @Test
    void itsIncludesAreReadAndDrawAnOldModsExponentialFog() {
        ResourceProvider files = at -> at.toString().equals("minecraft:shaders/include/fog.glsl")
                ? Optional.of(new Resource(null, () -> new ByteArrayInputStream(FOG.getBytes(StandardCharsets.UTF_8)))) : Optional.empty();
        var parts = GameShaderSource.text(files, "shaders/core/test.fsh", "#version 150\n\n#moj_import <fog.glsl>\n\nvoid main() {\n}\n");
        assertEquals(1, parts.size());
        String text = parts.get(0);
        assertTrue(text.startsWith("#version 150"), text);
        assertFalse(text.contains("#moj_import"), text);
        assertTrue(text.contains("if (fogStart > 5.0e-7 && fogStart < 4.0e-6) {"), text);
        assertTrue(text.contains("void main()"), text);
    }
}
