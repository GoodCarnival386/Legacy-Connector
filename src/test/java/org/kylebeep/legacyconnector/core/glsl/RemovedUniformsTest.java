package org.kylebeep.legacyconnector.core.glsl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.preprocessor.GlslPreprocessor;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Lines written for 1.20.1's entity shaders, put into 1.21.1's text of them. */
class RemovedUniformsTest {
    private static String file(String path) throws IOException {
        try (InputStream in = RemovedUniformsTest.class.getResourceAsStream("/assets/minecraft/shaders/" + path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static List<String> process(String source) {
        return new GlslPreprocessor() {
            @Override
            public String applyImport(boolean relative, String path) {
                try {
                    return file("include/" + path);
                } catch (IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            }
        }.process(source);
    }

    @Test
    void theViewRotationIsTheIdentityWhereTheGameNoLongerHasIt() throws IOException {
        String source = file("core/rendertype_entity_solid.vsh");
        int end = source.lastIndexOf('}');
        List<String> parts = process(source.substring(0, end) + "    vec3 world = IViewRotMat * Position;\n}\n");
        String all = String.join("", RemovedUniforms.declare(parts));
        assertTrue(all.startsWith("#version 150"));
        int declared = all.indexOf(RemovedUniforms.VIEW_ROTATION);
        assertTrue(declared > 0 && declared < all.indexOf("IViewRotMat * Position"));
        assertEquals(declared, all.lastIndexOf(RemovedUniforms.VIEW_ROTATION));
        assertTrue(all.substring(0, declared).endsWith("\n"));
    }

    @Test
    void aSourceThatDeclaresItKeepsItsOwn() {
        List<String> parts = List.of("#version 150\nuniform mat3 IViewRotMat;\n", "void main() { vec3 a = IViewRotMat * vec3(1.0); }\n");
        assertSame(parts, RemovedUniforms.declare(parts));
    }

    @Test
    void theGamesOwnSourcesStayAsTheyAre() throws IOException {
        List<String> parts = process(file("core/rendertype_entity_solid.vsh"));
        assertSame(parts, RemovedUniforms.declare(parts));
        List<String> comment = List.of("#version 150\n// IViewRotMat is gone\nvoid main() {}\n");
        assertSame(comment, RemovedUniforms.declare(comment));
    }

    @Test
    void extensionsStayInFrontOfIt() {
        String out = RemovedUniforms.declare(List.of("#version 150\n#extension GL_ARB_foo : enable\nvoid main() { vec3 a = IViewRotMat * vec3(1.0); }\n")).get(0);
        assertTrue(out.startsWith("#version 150\n#extension GL_ARB_foo : enable\n" + RemovedUniforms.VIEW_ROTATION));
    }
}
