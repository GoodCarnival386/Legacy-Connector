package org.kylebeep.legacyconnector.v1_13_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.13.2's icon number of a potion. */
class EffectIcon1132Test {
    private static class Plain extends MobEffect {
        Plain() {
            super(MobEffectCategory.HARMFUL, 0);
        }
    }

    private static final class Own extends Plain implements EffectIcon1132.OwnIndex, EffectIcon1132.OwnHasIcon {
        @Override
        public boolean func_76400_d() {
            return true;
        }

        @Override
        public int func_76392_e() {
            return EffectIcon1132.superIndex(this) + 1;
        }
    }

    @Test
    void aNumberIsAnIcon() {
        GameForTests.boot();
        var plain = new Plain();
        assertFalse(EffectIcon1132.hasIcon(plain));
        assertEquals(-1, EffectIcon1132.index(plain));
        EffectIcon1132.setIconIndex(plain, 3, 2);
        assertTrue(EffectIcon1132.hasIcon(plain));
        assertEquals(27, EffectIcon1132.index(plain));
        var own = new Own();
        assertTrue(EffectIcon1132.hasIcon(own));
        assertEquals(0, EffectIcon1132.index(own));
    }
}
