package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.serialization.Lifecycle;
import it.unimi.dsi.fastutil.ints.Int2ObjectRBTreeMap;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class LateRegistryIdsTest {
    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("own", path);
    }

    @Test
    void anEntryRegisteredLateGetsAPlaceAfterTheNotedOnes() {
        MappedRegistry<Object> registry = new MappedRegistry<>(ResourceKey.<Object>createRegistryKey(id("things")), Lifecycle.stable());
        Registry.register(registry, id("first"), new Object());
        Registry.register(registry, id("second"), new Object());
        var noted = new Int2ObjectRBTreeMap<ResourceLocation>();
        noted.put(0, id("first"));
        noted.put(1, id("second"));
        LateRegistryIds.complete(noted, registry);
        assertEquals("{0=>own:first, 1=>own:second}", noted.toString(), "nothing came late");

        Registry.register(registry, id("z_late"), new Object());
        Registry.register(registry, id("a_later"), new Object());
        LateRegistryIds.complete(noted, registry);
        LateRegistryIds.complete(noted, registry);
        assertEquals("{0=>own:first, 1=>own:second, 2=>own:z_late, 3=>own:a_later}", noted.toString());
    }
}
