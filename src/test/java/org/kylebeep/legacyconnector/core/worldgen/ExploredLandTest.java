package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The old biomes' ground beside chunks that were there before it. */
class ExploredLandTest {
    private static final String LAND = "minecraft:overworld";

    /** Writes a region file's table with these chunks (region coordinates, then chunks inside it). */
    private static void region(Path world, int rx, int rz, int[]... chunks) throws Exception {
        var table = ByteBuffer.allocate(8192);
        for (int[] c : chunks) table.putInt(4 * (c[1] * 32 + c[0]), 2 << 8 | 1);
        Files.createDirectories(world.resolve("region"));
        Files.write(world.resolve("region/r." + rx + "." + rz + ".mca"), table.array());
    }

    @Test
    void aNewWorldHasNone(@TempDir Path world) throws Exception {
        assertEquals(0, ExploredLand.enter(world, LAND, world).size());
        region(world, 0, 0, new int[] {3, 4});
        var again = ExploredLand.enter(world, LAND, world);
        assertEquals(0, again.size(), "made with the ground");
        assertEquals(1, again.part(12, 16));
    }

    @Test
    void theChunksFromBeforeAreKept(@TempDir Path world) throws Exception {
        region(world, 0, 0, new int[] {3, 4}, new int[] {31, 31});
        region(world, -1, -1, new int[] {31, 0});
        var land = ExploredLand.enter(world, LAND, world);
        assertTrue(land.has(3, 4) && land.has(31, 31) && land.has(-1, -32));
        assertFalse(land.has(4, 3) || land.has(-32, -1));
        region(world, 0, 0, new int[] {3, 4}, new int[] {31, 31}, new int[] {9, 9});
        assertEquals(3, ExploredLand.enter(world, LAND, world).size(), "the new one has the ground");
        // off for a while: only what came then is the game's land
        ExploredLand.leave(world, LAND, world);
        region(world, 0, 0, new int[] {3, 4}, new int[] {31, 31}, new int[] {9, 9}, new int[] {10, 9});
        ExploredLand.leave(world, LAND, world);
        land = ExploredLand.enter(world, LAND, world);
        assertTrue(land.has(10, 9) && land.has(3, 4));
        assertFalse(land.has(9, 9));
        assertEquals(4, ExploredLand.enter(world, LAND, world).size());
    }

    /** A player deletes region files, or single chunks with a tool, to have the land made anew. */
    @Test
    void deletedChunksAreForgotten(@TempDir Path world) throws Exception {
        region(world, 0, 0, new int[] {3, 4}, new int[] {9, 9});
        region(world, 5, 5, new int[] {0, 0});
        assertEquals(3, ExploredLand.enter(world, LAND, world).size());
        region(world, 0, 0, new int[] {9, 9});
        Files.delete(world.resolve("region/r.5.5.mca"));
        var land = ExploredLand.enter(world, LAND, world);
        assertEquals(1, land.size());
        assertEquals(1, land.part(161 * 4, 161 * 4), "nothing left to go over to");
        region(world, 0, 0, new int[] {3, 4}, new int[] {9, 9});
        region(world, 5, 5, new int[] {0, 0});
        assertEquals(1, ExploredLand.enter(world, LAND, world).size(), "made anew, with the ground");
        // deleted and made anew while the ground was off: the game's land
        ExploredLand.leave(world, LAND, world);
        Files.delete(world.resolve("region/r.5.5.mca"));
        ExploredLand.leave(world, LAND, world);
        region(world, 5, 5, new int[] {0, 0});
        land = ExploredLand.enter(world, LAND, world);
        assertTrue(land.has(160, 160) && land.has(9, 9));
        assertFalse(land.has(3, 4));
    }

    @Test
    void theGroundGrowsOverSevenChunks(@TempDir Path world) throws Exception {
        region(world, 0, 0, new int[] {0, 0});
        var land = ExploredLand.enter(world, LAND, world);
        assertEquals(0, land.part(0, 0));
        assertEquals(0, land.part(3, 3));
        assertEquals(0, land.part(4, 2), "the chunk's land is drawn up to here");
        double last = 0;
        for (int x = 5; x < 32; x++) {
            double part = land.part(x, 2);
            assertTrue(part > last && part - last < 0.06, x + ": " + part);
            last = part;
        }
        assertEquals(1, land.part(32, 2));
        assertEquals(1, land.part(-28, 0));
        assertEquals(1, land.part(4000, 0));
    }

    @Test
    void theLandBesideThemIsTheGames(@TempDir Path world) throws Exception {
        org.kylebeep.legacyconnector.GameForTests.entities();
        var game = VanillaRegistries.createLookup();
        var own = game.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD).value();
        region(world, 0, 0, new int[] {0, 0});
        OldGround.Places hills = (x, z) -> new OldGround.Place(1.1F, 0.5F);
        var functions = game.lookupOrThrow(Registries.DENSITY_FUNCTION);
        var plain = depth(game, own);
        var all = depth(game, OldGround.wire(own, functions, new OldGround(1, false, hills)));
        var beside = depth(game, OldGround.wire(own, functions, new OldGround(1, false, hills, ExploredLand.enter(world, LAND, world))));
        for (int x : new int[] {0, 8, 16}) assertEquals(plain.compute(at(x)), beside.compute(at(x)), 1e-9);
        assertEquals((plain.compute(at(72)) + all.compute(at(72))) / 2, beside.compute(at(72)), 1e-6, "half the way");
        for (int x : new int[] {128, 4000, -112}) assertEquals(all.compute(at(x)), beside.compute(at(x)), 1e-9);
    }

    private static DensityFunction depth(net.minecraft.core.HolderLookup.Provider game, NoiseGeneratorSettings settings) {
        return RandomState.create(settings, game.lookupOrThrow(Registries.NOISE), 1).sampler().depth();
    }

    private static DensityFunction.FunctionContext at(int x) {
        return new DensityFunction.SinglePointContext(x, 64, 0);
    }

    /** The mark of a world created with the old biomes' land stays, whatever is noted beside it; a world without one never gets it later. */
    @Test
    void theMarkIsWrittenOnceAndStays(@TempDir Path world, @TempDir Path old) throws Exception {
        assertFalse(ExploredLand.begunWithIt(old, false));
        assertFalse(Files.exists(old.resolve("data")), "nothing is written into a world from before");
        region(old, 0, 0, new int[] {3, 4});
        ExploredLand.enter(old, LAND, old);
        assertFalse(ExploredLand.begunWithIt(old, false), "on for a while (all) is not created with it");

        assertTrue(ExploredLand.begunWithIt(world, true));
        assertEquals(0, ExploredLand.enter(world, LAND, world).size());
        region(world, 0, 0, new int[] {3, 4});
        ExploredLand.leave(world, LAND, world);
        region(world, 0, 0, new int[] {3, 4}, new int[] {5, 5});
        assertTrue(ExploredLand.begunWithIt(world, false), "the setting was off meanwhile");
        var land = ExploredLand.enter(world, LAND, world);
        assertTrue(land.has(5, 5) && !land.has(3, 4), "made while it was off");
        assertTrue(ExploredLand.begunWithIt(world, false));
    }
}
