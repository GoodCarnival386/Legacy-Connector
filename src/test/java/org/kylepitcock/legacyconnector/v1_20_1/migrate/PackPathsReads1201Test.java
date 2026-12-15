package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceProvider;
import org.junit.jupiter.api.Test;

/** A 1.20.1 mod's own data reads ({@link PackPaths1201#getResource} and friends): the 1.21.1 folder first, the path as written after it. */
class PackPathsReads1201Test {
    private static final Resource TEMPLATE = new Resource(null, () -> new ByteArrayInputStream(new byte[0]));
    private static final Resource OLD = new Resource(null, () -> new ByteArrayInputStream(new byte[0]));

    private static ResourceProvider provider(Map<String, Resource> files) {
        return loc -> Optional.ofNullable(files.get(loc.toString()));
    }

    @Test
    void aLegacyFolderIsReadFromTheModernOne() throws Exception {
        ResourceProvider p = provider(Map.of("mod:structure/tower/realm.nbt", TEMPLATE, "mod:tags/item/gems.json", TEMPLATE));
        assertSame(TEMPLATE, PackPaths1201.getResource(p, ResourceLocation.parse("mod:structures/tower/realm.nbt")).orElseThrow());
        assertSame(TEMPLATE, PackPaths1201.getResourceOrThrow(p, ResourceLocation.parse("mod:tags/items/gems.json")));
        assertTrue(PackPaths1201.open(p, ResourceLocation.parse("mod:structures/tower/realm.nbt")) != null);
    }

    @Test
    void thePathAsWrittenStillAnswersWhenTheModernOneIsMissing() {
        ResourceProvider p = provider(Map.of("mod:structures/old.nbt", OLD, "mod:textures/block/a.png", OLD));
        assertSame(OLD, PackPaths1201.getResource(p, ResourceLocation.parse("mod:structures/old.nbt")).orElseThrow());
        assertSame(OLD, PackPaths1201.getResource(p, ResourceLocation.parse("mod:textures/block/a.png")).orElseThrow());
    }

    @Test
    void aMissingFileNamesTheLocationTheModAskedFor() {
        var e = assertThrows(FileNotFoundException.class, () -> PackPaths1201.getResourceOrThrow(provider(Map.of()), ResourceLocation.parse("mod:loot_tables/a.json")));
        assertTrue(e.getMessage().equals("mod:loot_tables/a.json"), e.getMessage());
    }
}
