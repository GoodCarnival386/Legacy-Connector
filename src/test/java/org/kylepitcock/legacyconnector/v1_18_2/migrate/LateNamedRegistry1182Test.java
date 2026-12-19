package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_18_2.Registry1182;

/**
 * Forge 36: a mod asks for the register of another mod's registry by entry class ({@code DeferredRegister.create(MultiPartType.class, modid)}) while it
 * constructs, and the owner names the registry later, in the NewRegistry event ({@code RegistryBuilder.setType(MultiPartType.class)}). The register
 * must move to that registry, or its entries never reach it.
 */
class LateNamedRegistry1182Test {
    /** An entry class no registry is known for. */
    static final class PartType {}

    @Test
    void aRegisterAskedForByClassMovesToTheRegistryMadeLater() {
        // what create(PartType.class, modid) answers while no registry is known for the class
        DeferredRegister<?> early = Registries1182.provisional(PartType.class, "projectred-transmission");
        ResourceKey<net.minecraft.core.Registry<PartType>> key = ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath("cb_multipart", "multipart_types"));
        assertNotEquals(key, early.getRegistryKey());
        Registry1182.modRegistry(key, PartType.class);
        assertEquals(key, early.getRegistryKey());
        // asked for after the registry is named: that registry at once
        assertEquals(key, Registries1182.keyOf(PartType.class));
    }
}
