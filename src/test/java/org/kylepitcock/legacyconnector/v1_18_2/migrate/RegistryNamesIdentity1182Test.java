package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/**
 * Registry entries whose {@code hashCode}/{@code equals} use their registry name (Astral Sorcery 1.16's {@code Constellation}): the layer's per-entry
 * maps are keyed by identity, so asking for the name never calls back into the entry's {@code hashCode} (it used to recurse until a StackOverflowError).
 */
class RegistryNamesIdentity1182Test {
    /** An entry as a 1.16 mod writes it: equal by registry name, hashed by it. */
    static final class NamedByRegistry {
        @Override
        public int hashCode() {
            ResourceLocation name = RegistryNames1182.getRegistryName(this);
            return name == null ? 0 : name.hashCode();
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof NamedByRegistry other)) return false;
            ResourceLocation name = RegistryNames1182.getRegistryName(this);
            return name != null && name.equals(RegistryNames1182.getRegistryName(other));
        }
    }

    @Test
    void aNameSetByTheModIsReadWithoutCallingTheEntrysHashCode() {
        NamedByRegistry entry = new NamedByRegistry();
        ResourceLocation name = ResourceLocation.fromNamespaceAndPath("astralsorcery", "discidia");
        RegistryNames1182.setRegistryName(entry, name);
        assertEquals(name, RegistryNames1182.getRegistryName(entry));
        assertEquals(name.hashCode(), entry.hashCode());
    }

    @Test
    void twoEntriesEqualByNameKeepTheirOwnNamesAndDelegates() {
        NamedByRegistry a = new NamedByRegistry();
        NamedByRegistry b = new NamedByRegistry();
        ResourceLocation name = ResourceLocation.fromNamespaceAndPath("test", "same");
        RegistryNames1182.setRegistryName(a, name);
        RegistryNames1182.setRegistryName(b, ResourceLocation.fromNamespaceAndPath("test", "other"));
        assertEquals(name, RegistryNames1182.getRegistryName(a));
        RegistryNames1182.setRegistryName(b, name);
        assertEquals(a, b);
        assertSame(RegistryNames1182.delegate(a), RegistryNames1182.delegate(a));
        assertNotSame(RegistryNames1182.delegate(a), RegistryNames1182.delegate(b));
        assertSame(a, RegistryNames1182.delegate(a).get());
        assertSame(b, RegistryNames1182.delegate(b).get());
    }
}
