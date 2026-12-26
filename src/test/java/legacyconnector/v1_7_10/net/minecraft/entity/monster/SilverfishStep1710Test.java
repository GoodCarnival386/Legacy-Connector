package legacyconnector.v1_7_10.net.minecraft.entity.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod's silverfish patters, whatever it walks on (EntitySilverfish.playStepSound of 1.7.10). */
class SilverfishStep1710Test {
    private static class Patter extends EntitySilverfish {
        String heard;

        Patter() {
            super((legacyconnector.v1_7_10.net.minecraft.world.World) null);
        }

        @Override
        public void playSound(String name, float volume, float pitch) {
            heard = name + " " + volume + " " + pitch;
        }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void itHasItsOwnStep() throws Exception {
        var fish = Allocated.of(Patter.class);
        fish.playStepSound(0, 64, 0, null);
        assertEquals("mob.silverfish.step 0.15 1.0", fish.heard);
    }
}
