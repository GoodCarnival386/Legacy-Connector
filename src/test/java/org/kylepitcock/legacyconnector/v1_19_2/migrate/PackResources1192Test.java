package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import org.junit.jupiter.api.Test;

/** 1.21.1's pack methods answered from a 1.18.2 pack's old ones. */
class PackResources1192Test {
    private static final ResourceLocation A = ResourceLocation.fromNamespaceAndPath("m", "tags/blocks/a.json");

    private static final class Pack implements LegacyPack1192 {
        final Map<ResourceLocation, String> files = Map.of(A, "a");

        public InputStream legacyconnector$open(PackType type, ResourceLocation id) throws FileNotFoundException {
            String s = files.get(id);
            if (s == null) throw new FileNotFoundException(id.toString());
            return new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8));
        }

        public boolean legacyconnector$has(PackType type, ResourceLocation id) {
            return files.containsKey(id);
        }

        public Collection<ResourceLocation> legacyconnector$list(PackType type, String namespace, String path) {
            return files.keySet().stream().filter(id -> id.getNamespace().equals(namespace) && id.getPath().startsWith(path)).toList();
        }

        public InputStream legacyconnector$root(String name) throws FileNotFoundException {
            throw new FileNotFoundException(name);
        }
    }

    @Test
    void listingAndOpeningGoThroughTheOldMethods() throws Exception {
        Pack p = new Pack();
        List<ResourceLocation> seen = new ArrayList<>();
        List<String> read = new ArrayList<>();
        PackResources1192.listResources(p, PackType.SERVER_DATA, "m", "tags", (id, s) -> {
            seen.add(id);
            try (InputStream in = s.get()) {
                read.add(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        assertEquals(List.of(A), seen);
        assertEquals(List.of("a"), read);
        assertNull(PackResources1192.resource(p, PackType.SERVER_DATA, ResourceLocation.fromNamespaceAndPath("m", "none")));
        try (InputStream in = PackResources1192.resource(p, PackType.SERVER_DATA, A).get()) {
            assertEquals("a", new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        assertNull(PackResources1192.root(p, new String[] {"pack.png"}));
    }
}
