package org.kylebeep.legacyconnector.loader.fabric;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.ConnectorPlaceholder;
import org.kylebeep.legacyconnector.loader.LegacyJarInspector;

class ConnectorPlaceholderTest {
    private static final String TOML = """
            modLoader = "javafml"
            loaderVersion = "[4,)"
            [[mods]]
            modId = "wrapped"
            [properties]
            "connector:placeholder" = true
            [[dependencies.wrapped]]
            modId = "connectormod"
            mandatory = true
            """;

    private static String minecraft(String range) {
        return "[[dependencies.wrapped]]\nmodId = \"minecraft\"\nmandatory = true\nversionRange = \"" + range + "\"\n";
    }

    private static byte[] zip(String... namesAndContents) throws IOException {
        var out = new ByteArrayOutputStream();
        write(out, namesAndContents);
        return out.toByteArray();
    }

    private static void write(OutputStream out, String... namesAndContents) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            for (int i = 0; i < namesAndContents.length; i += 2) {
                zip.putNextEntry(new ZipEntry(namesAndContents[i]));
                zip.write(namesAndContents[i + 1].getBytes(StandardCharsets.ISO_8859_1));
            }
        }
    }

    private static Path jar(Path dir, String name, String... namesAndContents) throws IOException {
        Path jar = dir.resolve(name);
        write(Files.newOutputStream(jar), namesAndContents);
        return jar;
    }

    @Test
    void theMarkedTomlIsNoForgeMod(@TempDir Path temp) throws Exception {
        Path marked = jar(temp, "marked.jar", "META-INF/mods.toml", TOML + minecraft("[1.20.1]"), "fabric.mod.json", "{\"id\":\"wrapped_wrapper\"}");
        assertTrue(ConnectorPlaceholder.is(marked));
        assertNull(LegacyJarInspector.inspect(marked));
        assertNull(LegacyJarInspector.inspectNested(marked));
        // without a fabric.mod.json there is nothing for Connector; without the marker it is a Forge mod that needs Connector
        assertFalse(ConnectorPlaceholder.is(jar(temp, "alone.jar", "META-INF/mods.toml", TOML)));
        assertFalse(ConnectorPlaceholder.is(jar(temp, "forge.jar", "META-INF/mods.toml", TOML.replace("\"connector:placeholder\" = true", "# \"connector:placeholder\" = true"),
                "fabric.mod.json", "{}")));
    }

    @Test
    void theVersionIsTheTomlsWhenTheWrapperNamesNone(@TempDir Path temp) throws Exception {
        FabricMetadata meta = FabricMetadata.of(jar(temp, "a.jar", "META-INF/mods.toml", TOML + minecraft("[1.20.1]"), "fabric.mod.json", "{\"id\":\"wrapped_wrapper\"}"));
        assertTrue(meta.isFor(FabricSource.MC_1_20_1, false));
        assertFalse(meta.isFor(FabricSource.MC_1_19_2, false));
        // a range that holds the host version too is Connector's own business outside the version's folder
        meta = FabricMetadata.of(jar(temp, "b.jar", "META-INF/mods.toml", TOML + minecraft("[1.20.1,)"), "fabric.mod.json", "{\"id\":\"wrapped_wrapper\"}"));
        assertFalse(meta.isFor(FabricSource.MC_1_20_1, false));
        assertTrue(meta.openRange());
        // the jar's own word comes first
        meta = FabricMetadata.of(jar(temp, "c.jar", "META-INF/mods.toml", TOML + minecraft("[1.20.1]"), "fabric.mod.json", "{\"id\":\"wrapped\",\"depends\":{\"minecraft\":\"1.19.2\"}}"));
        assertTrue(meta.isFor(FabricSource.MC_1_19_2, false));
        assertFalse(meta.isFor(FabricSource.MC_1_20_1, false));
    }

    @Test
    void withoutARangeTheNestedModOfTheSameIdSays(@TempDir Path temp) throws Exception {
        String library = new String(zip("fabric.mod.json", "{\"id\":\"lib\",\"depends\":{\"minecraft\":\">=1.16\"}}"), StandardCharsets.ISO_8859_1);
        String mod = new String(zip("fabric.mod.json", "{\"id\":\"wrapped\",\"depends\":{\"minecraft\":\"1.18.2\"}}"), StandardCharsets.ISO_8859_1);
        Path jar = jar(temp, "n.jar", "META-INF/mods.toml", TOML, "fabric.mod.json", "{\"id\":\"wrapped_wrapper\",\"jars\":[{\"file\":\"lib.jar\"},{\"file\":\"mod.jar\"}]}",
                "lib.jar", library, "mod.jar", mod);
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            assertEquals("wrapped", ConnectorPlaceholder.modId(zip));
            assertEquals(List.of(), ConnectorPlaceholder.minecraft(zip));
        }
        FabricMetadata meta = FabricMetadata.of(jar);
        assertTrue(meta.isFor(FabricSource.MC_1_18_2, false));
        assertFalse(meta.isFor(FabricSource.MC_1_16_5, false));
    }
}
