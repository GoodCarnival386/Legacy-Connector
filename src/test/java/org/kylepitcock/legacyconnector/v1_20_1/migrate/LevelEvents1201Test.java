package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Proxy;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.GameForTests;

/** The numbers of level events between a mod up to 1.20.1 and 1.21.1 (both read from the versions' {@code LevelRenderer.levelEvent}). */
class LevelEvents1201Test {
    @Test
    void aRecordStopsAsInTheModsVersion() {
        assertEquals(1010, LevelEvents1201.gameType(1010, true, true), "a disc plays");
        assertEquals(1010, LevelEvents1201.gameType(1010, true, false));
        assertEquals(1011, LevelEvents1201.gameType(1010, false, true), "up to 1.19.2 no disc stopped the record");
        assertEquals(1010, LevelEvents1201.gameType(1010, false, false), "1.20.1 ignored an item that is no disc");
        assertEquals(1011, LevelEvents1201.gameType(1011, true, false), "1.20.1 stopped a record with 1011");
    }

    @Test
    void theClosingIronDoorOfOlderModsIsNoStoppedRecord() {
        int moved = LevelEvents1201.gameType(1011, true, true);
        assertEquals(LevelEvents1201.MOVED + 1011, moved);
        assertEquals(1011, LevelEvents1201.modType(moved, true), "a mod's override sees its own number");
        assertEquals(1010, LevelEvents1201.modType(1011, true), "the game stops a record: 1010 with no item up to 1.19.2");
        assertEquals(0, LevelEvents1201.modData(null, 1011, 7, true));
        assertEquals(1011, LevelEvents1201.modType(1011, false));
    }

    @Test
    void everyOtherNumberComesBackAsItWas() {
        for (int type = 1000; type < 3100; type++) {
            for (boolean before120 : new boolean[] {true, false}) {
                assertEquals(type, LevelEvents1201.modType(LevelEvents1201.gameType(type, true, before120), before120), "event " + type);
                if (type != 1010) assertEquals(5, LevelEvents1201.gameData(null, type, 5));
            }
        }
    }

    @Test
    void aSongWithoutADiscSurvivesAWrappingLevel() {
        assertEquals(3, LevelEvents1201.gameData(null, 1010, -4), "modData hands song 3 on as -(3 + 1)");
        assertEquals(-4, LevelEvents1201.modData(null, 1010, -4, false));
    }

    @Test
    void particlesAsTheOldGameCountedThem() {
        GameForTests.boot();
        assertEquals(1 + 45, particles(Blocks.STONE, 0), "0 is 15, three times that over a solid block");
        assertEquals(1 + 30, particles(Blocks.WATER, 10));
        assertEquals(1 + 10, particles(Blocks.OAK_FENCE, 10), "takes no bone meal: 1.21.1 shows none");
        assertEquals(0, particles(Blocks.AIR, 10));
    }

    private static int particles(Block block, int count) {
        int[] seen = new int[1];
        RandomSource random = RandomSource.create(1);
        LevelAccessor level = (LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(), new Class<?>[] {LevelAccessor.class}, (p, m, a) -> switch (m.getName()) {
            case "getBlockState" -> block.defaultBlockState();
            case "getRandom" -> random;
            case "addParticle" -> {
                seen[0]++;
                yield null;
            }
            default -> throw new UnsupportedOperationException(m.toString());
        });
        LevelEvents1201.addGrowthParticles(level, new BlockPos(3, 64, 5), count);
        return seen[0];
    }
}
