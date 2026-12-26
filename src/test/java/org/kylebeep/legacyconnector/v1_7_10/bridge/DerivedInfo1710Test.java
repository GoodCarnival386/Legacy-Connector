package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.chunk.EmptyChunk;
import legacyconnector.v1_7_10.net.minecraft.world.storage.DerivedWorldInfo;
import legacyconnector.v1_7_10.net.minecraft.world.storage.WorldInfo;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** The info of a mod's dimension reads the overworld's and changes nothing in it; an empty chunk's random is every chunk's. */
class DerivedInfo1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static WorldInfo overworld() {
        var tag = new NBTTagCompound();
        tag.setString("LevelName", "home");
        tag.setLong("Time", 500L);
        tag.setLong("LastPlayed", 1234L);
        tag.setLong("SizeOnDisk", 99L);
        tag.setInteger("rainTime", 70);
        tag.setInteger("thunderTime", 80);
        tag.setInteger("version", 19133);
        var player = new NBTTagCompound();
        player.setInteger("Score", 7);
        tag.setTag("Player", player);
        return new WorldInfo(tag);
    }

    @Test
    void itReadsTheOverworlds() {
        var derived = new DerivedWorldInfo(overworld());
        assertEquals(70, derived.getRainTime());
        assertEquals(80, derived.getThunderTime());
        assertEquals(1234L, derived.getLastTimePlayed());
        assertEquals(99L, derived.getSizeOnDisk());
        assertEquals(7, derived.getPlayerNBTTagCompound().getInteger("Score"));
        assertEquals("home", derived.getNBTTagCompound().getString("LevelName"));
        assertFalse(derived.cloneNBTCompound(null).hasKey("Player"));
    }

    @Test
    void itChangesNothing() {
        var behind = overworld();
        var derived = new DerivedWorldInfo(behind);
        derived.setWorldName("moon");
        derived.setSaveVersion(1);
        derived.incrementTotalWorldTime(9L);
        assertEquals("home", behind.getWorldName());
        assertEquals(19133, behind.getSaveVersion());
        assertEquals(500L, behind.getWorldTotalTime());
    }

    @Test
    void aCopyGoesItsOwnWay() {
        var first = overworld();
        var copy = new WorldInfo(first);
        copy.setRainTime(5);
        copy.setWorldName("moon");
        assertEquals(70, first.getRainTime());
        assertEquals("home", first.getWorldName());
        assertEquals(5, copy.getRainTime());
        assertEquals(500L, copy.getWorldTotalTime());
        assertNull(new WorldInfo(new NBTTagCompound()).getPlayerNBTTagCompound());
    }

    public static class Seeded extends World {
        public Seeded() {
            super((net.minecraft.world.level.Level) null);
        }

        @Override
        public long getSeed() {
            return 42L;
        }
    }

    /** 100 chunks out the products no longer fit an int; the game let them overflow. */
    @Test
    void theRandomOfAFarEmptyChunk() throws ReflectiveOperationException {
        int x = 100, z = -200;
        long seed = 42L + (long) (x * x * 4987142) + (long) (x * 5947611) + (long) (z * z) * 4392871L + (long) (z * 389711) ^ 987234911L;
        var chunk = new EmptyChunk(Allocated.of(Seeded.class), x, z);
        assertEquals(new Random(seed).nextLong(), chunk.getRandomWithSeed(987234911L).nextLong());
    }
}
