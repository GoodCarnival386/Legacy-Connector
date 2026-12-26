package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class OldPortalWaitTest {
    abstract static class Butterfly extends legacyconnector.v1_7_10.net.minecraft.entity.Entity {
        Butterfly() {
            super((legacyconnector.v1_7_10.net.minecraft.world.World) null);
        }

        @Override
        public int getMaxInPortalTime() {
            return 100;
        }
    }

    abstract static class Blue extends Butterfly {}

    abstract static class Silent extends legacyconnector.v1_7_10.net.minecraft.entity.Entity {
        Silent() {
            super((legacyconnector.v1_7_10.net.minecraft.world.World) null);
        }
    }

    @Test
    void onlyAClassThatAnswersItselfIsAsked() {
        assertTrue(OldPortalWait.answers(Butterfly.class));
        assertTrue(OldPortalWait.answers(Blue.class));
        assertFalse(OldPortalWait.answers(Silent.class));
        assertFalse(OldPortalWait.answers(legacyconnector.v1_7_10.net.minecraft.entity.Entity.class));
    }
}
