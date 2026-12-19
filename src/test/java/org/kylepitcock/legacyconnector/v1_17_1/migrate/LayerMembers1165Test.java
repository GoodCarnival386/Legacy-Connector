package org.kylepitcock.legacyconnector.v1_17_1.migrate;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyArmorMaterials;

/** Layer members 1.16.5 mods asked for (round 10, layer area): the empty tag container, the armor health table. */
class LayerMembers1165Test {
    @Test
    void emptyContainerHasNoTags() {
        assertNotSame(TagContainer1171.host(), TagContainer1171.EMPTY);
        assertTrue(TagContainer1171.EMPTY.getOrEmpty(ResourceKey.createRegistryKey(ResourceLocation.withDefaultNamespace("block"))).getAllTags().isEmpty());
    }

    @Test
    void healthPerSlotIs116sTable() {
        assertArrayEquals(new int[] {13, 15, 16, 11}, LegacyArmorMaterials.HEALTH_PER_SLOT);
    }
}
