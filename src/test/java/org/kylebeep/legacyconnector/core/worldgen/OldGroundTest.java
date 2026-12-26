package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The old biomes' own ground in the game's land. */
class OldGroundTest {
    private static final OldGround.Place SWAMP = new OldGround.Place(-0.2F, 0.1F, false), HILLS = new OldGround.Place(1.1F, 0.5F, false);
    private static HolderLookup.Provider game;

    @BeforeAll
    static void game() throws Exception {
        org.kylebeep.legacyconnector.GameForTests.entities();
        game = VanillaRegistries.createLookup();
    }

    /** An old biome west of x = 0, the game's land east of it, a river from x = -40 to -36. */
    private static OldGround ground(OldGround.Place place) {
        return new OldGround(1, false, (x, z) -> x >= 0 ? OldGround.Place.LAND : x >= -40 && x < -36 ? OldGround.Place.WATER : place);
    }

    /** The mean y of a ground's surface far from the border. */
    private static double surface(OldGround ground) {
        double sum = 0;
        for (int i = 0; i < 400; i++) sum += ground.offset(-1000 - i * 7, i * 13) * 128 + 128;
        return sum / 400;
    }

    @Test
    void theOldNumbersMakeTheHeightAndTheRelief() {
        // 1.7.10: y 68 + 32 * ((height * 4 - 1) / 8 + noise) * 8.5 / 8, the noise a little below 0
        assertEquals(68 + 34 * -0.225, surface(ground(SWAMP)), 3);
        assertEquals(68 + 34 * 0.425, surface(ground(HILLS)), 3);
        assertEquals(0.75 / 0.19, ground(SWAMP).factor(-1000, 0), 0.001);
        assertEquals(0.75 / 0.55, ground(HILLS).factor(-1000, 0), 0.001);
    }

    @Test
    void itPassesIntoTheGamesLandAndLeavesRiversAlone() {
        var ground = ground(HILLS);
        assertEquals(1, ground.weight(-15, 3), 0.001);
        assertEquals(0.5, (ground.weight(-1, 3) + ground.weight(0, 3)) / 2, 0.001);
        assertEquals(0, ground.weight(OldGround.BORDER / 2 + 1, 3), 0.001);
        for (int x = -15; x < 10; x++) assertTrue(ground.weight(x, 3) >= ground.weight(x + 1, 3), "at " + x);
        for (int x = -40; x < -36; x++) assertEquals(0, ground.weight(x, 3), "in the river at " + x);
        assertTrue(ground.weight(-41, 3) < 0.1, "at the bank");
        assertEquals(1, ground.weight(-40 - OldGround.BANK - 1, 3), 0.001);
    }

    /** The parts of a tile do not depend on which tile was asked for first. */
    @Test
    void theOrderOfAskingDoesNotMatter() {
        var one = ground(SWAMP);
        var two = ground(SWAMP);
        one.offset(-70, 5);
        for (int x = 20; x > -80; x--) two.offset(x, 5);
        for (int x = -80; x < 20; x++) {
            assertEquals(one.weight(x, 5), two.weight(x, 5));
            assertEquals(one.offset(x, 5), two.offset(x, 5));
        }
    }

    private static double density(NoiseGeneratorSettings settings, int x, int y) {
        return RandomState.create(settings, game.lookupOrThrow(Registries.NOISE), 1).router().finalDensity().compute(new DensityFunction.SinglePointContext(x, y, 0));
    }

    @Test
    void theGamesLandTakesIt() {
        var noise = game.lookupOrThrow(Registries.NOISE_SETTINGS);
        var functions = game.lookupOrThrow(Registries.DENSITY_FUNCTION);
        for (var key : new ResourceKey[] {NoiseGeneratorSettings.OVERWORLD, NoiseGeneratorSettings.LARGE_BIOMES, NoiseGeneratorSettings.AMPLIFIED}) {
            @SuppressWarnings("unchecked")
            var own = noise.getOrThrow((ResourceKey<NoiseGeneratorSettings>) key).value();
            assertEquals(key == NoiseGeneratorSettings.AMPLIFIED, OldGround.amplified(own, functions));
            var shaped = OldGround.wire(own, functions, ground(HILLS));
            assertNotNull(shaped, "" + key);
            for (int y = 40; y < 120; y += 8) assertEquals(density(own, 4000, y), density(shaped, 4000, y), "the game's own land at " + y);
            assertTrue(density(shaped, -4000, 50) > 0 || density(shaped, -4100, 50) > 0, "rock under the hills");
            assertTrue(density(shaped, -4000, 200) < 0, "air over the hills");
        }
        assertNull(OldGround.wire(noise.getOrThrow(NoiseGeneratorSettings.NETHER).value(), functions, ground(HILLS)));
    }
}
