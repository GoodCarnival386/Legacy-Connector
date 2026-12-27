package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Which world generators of old mods are buildings, by what their code writes. */
class StructureCodeTest {
    @org.junit.jupiter.api.BeforeAll
    static void boot() throws Exception {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    interface World {
        void setBlock(int x, int y, int z, int block);
    }

    /** The game's own class: not a mod's. */
    abstract static class WorldGenerator {
        abstract boolean generate(World w, int x, int y, int z);
    }

    /** A mod's base class with a helper that writes. */
    abstract static class ModBase extends WorldGenerator {
        void put(World w, int x, int y, int z, int block) {
            if (block >= 0) w.setBlock(x, y, z, block);
        }

        void note(int block) {}
    }

    static class House extends ModBase {
        @Override
        boolean generate(World w, int x, int y, int z) {
            put(w, x, y, z, 1); put(w, x, y, z, 2); put(w, x, y, z, 3); put(w, x, y, z, 4); put(w, x, y, z, 5); put(w, x, y, z, 6);
            put(w, x, y, z, 7); put(w, x, y, z, 8); put(w, x, y, z, 9); put(w, x, y, z, 10); put(w, x, y, z, roof()); put(w, x, y, z, 12);
            return true;
        }

        int roof() {
            return 11;
        }
    }

    /** The same building with another roof. */
    static class Inn extends House {
        @Override
        int roof() {
            return 20;
        }
    }

    static class Flowers extends ModBase {
        @Override
        boolean generate(World w, int x, int y, int z) {
            for (int i = 0; i < 9; i++) put(w, x + i, y, z, 1);
            note(1); note(2); note(3); note(4); note(5); note(6); note(7); note(8); note(9); note(10); note(11); note(12);
            return true;
        }
    }

    /** A tree with a helper of its own: no mod class above it. */
    static class Tree extends WorldGenerator {
        @Override
        boolean generate(World w, int x, int y, int z) {
            leaf(w, x, y, z); leaf(w, x, y, z); leaf(w, x, y, z); leaf(w, x, y, z); leaf(w, x, y, z); leaf(w, x, y, z);
            leaf(w, x, y, z); leaf(w, x, y, z); leaf(w, x, y, z); leaf(w, x, y, z); leaf(w, x, y, z); leaf(w, x, y, z);
            return true;
        }

        void leaf(World w, int x, int y, int z) {
            w.setBlock(x, y, z, 1);
        }
    }

    @Test
    void aBuildingMayWriteThroughItsModsBaseClass() {
        Map<String, String> parents = new HashMap<>();
        for (Class<?> c : new Class<?>[] {ModBase.class, House.class, Inn.class, Flowers.class, Tree.class}) parents.put(name(c), name(c.getSuperclass()));
        var code = new StructureCode(StructureCodeTest::bytes, parents);
        assertTrue(code.buildsStructure(name(House.class)));
        assertTrue(code.buildsStructure(name(Inn.class)), "built by the class above it");
        assertFalse(code.buildsStructure(name(Flowers.class)), "one write in a loop");
        assertFalse(code.buildsStructure(name(Tree.class)));
        assertFalse(code.buildsStructure("no/such/Thing"));
    }

    @Test
    void theGameStartsNoRecordedStructure() {
        var placement = new RecordedPlacement(5);
        assertFalse(placement.isPlacementChunk(null, 3, 4));
        assertEquals(new net.minecraft.world.level.ChunkPos(3, 4), placement.getPotentialStructureChunk(1L, 3, 4), "/locate looks at every chunk");
        assertEquals(new net.minecraft.core.BlockPos(56, 0, 72), placement.getLocatePos(new net.minecraft.world.level.ChunkPos(3, 4)));
    }

    private static String name(Class<?> c) {
        return c.getName().replace('.', '/');
    }

    private static byte[] bytes(String name) {
        try (var in = StructureCodeTest.class.getClassLoader().getResourceAsStream(name + ".class")) {
            return in == null ? null : in.readAllBytes();
        } catch (IOException e) {
            return null;
        }
    }
}
