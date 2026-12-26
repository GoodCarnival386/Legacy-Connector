package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** TerraBlender fills a chunk's biomes from a clone of the world's source: the old mods' biomes were on the map and not in the land. */
class CopiedBiomeSourceTest {
    /** What the mixin makes of a source: the field is set when it is made and copied by {@code clone()}. */
    private static final class Source implements CopiedBiomeSource, Cloneable {
        private final Object original = this;

        @Override
        public Object legacyconnector$original() {
            return original;
        }

        @Override
        public Source clone() throws CloneNotSupportedException {
            return (Source) super.clone();
        }
    }

    @Test
    void theVariantsKnowACloneOfTheirSource() throws CloneNotSupportedException {
        Source world = new Source(), nether = new Source();
        assertTrue(BiomeVariants.contains(java.util.List.of(nether, world), world.clone()));
        assertFalse(BiomeVariants.contains(java.util.List.of(world), nether.clone()));
        assertFalse(BiomeVariants.contains(java.util.List.of(), world));
    }

    @Test
    void aCloneCountsAsItsSource() throws CloneNotSupportedException {
        Source world = new Source(), copy = world.clone();
        assertNotSame(world, copy);
        assertTrue(CopiedBiomeSource.same(world, world));
        assertTrue(CopiedBiomeSource.same(world, copy));
        assertTrue(CopiedBiomeSource.same(world, copy.clone()));
    }

    @Test
    void anotherSourceDoesNot() throws CloneNotSupportedException {
        Source world = new Source(), nether = new Source();
        assertFalse(CopiedBiomeSource.same(world, nether));
        assertFalse(CopiedBiomeSource.same(world, nether.clone()));
        assertFalse(CopiedBiomeSource.same(world, new Object()));
        assertFalse(CopiedBiomeSource.same(world, null));
    }
}
