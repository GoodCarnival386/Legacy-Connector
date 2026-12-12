package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;

/** Transformers of 1.4.7 to 1.6.4 name vanilla classes by their obfuscated names; the coremod class loader serves those as bare classes. */
class NotchStubTest {
    @Test
    void anObfuscatedVanillaNameIsServedAsABareClass() {
        byte[] bytes = LegacyCoreModTransformers.notchStub("atp");
        assertNotNull(bytes, "atp is a class of the 1.6.4 table");
        assertEquals("atp", new ClassReader(bytes).getClassName());
        assertEquals("java/lang/Object", new ClassReader(bytes).getSuperName());
    }

    @Test
    void namesWithAPackageOrWithoutATableEntryAreNotStubbed() {
        assertNull(LegacyCoreModTransformers.notchStub("net/minecraft/block/Block"));
        assertNull(LegacyCoreModTransformers.notchStub("NotAnObfuscatedName"));
    }
}
