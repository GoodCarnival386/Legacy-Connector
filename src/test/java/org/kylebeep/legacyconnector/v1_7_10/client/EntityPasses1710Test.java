package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityPig;
import legacyconnector.v1_7_10.net.minecraftforge.client.ForgeHooksClient;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** An entity is drawn in the passes it asks for, and its renderer reads which one it is. */
class EntityPasses1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    static class Aura extends EntityPig {
        Aura() {
            super((legacyconnector.v1_7_10.net.minecraft.world.World) null);
        }

        @Override
        public boolean shouldRenderInPass(int pass) {
            return pass == 1;
        }
    }

    static class Train extends Aura {
        @Override
        public boolean shouldRenderInPass(int pass) {
            return true;
        }
    }

    static class Seat extends Aura {
        @Override
        public boolean shouldRenderInPass(int pass) {
            return false;
        }
    }

    private static List<Integer> passes(Class<? extends EntityLivingBase> type) throws Exception {
        var drawn = new ArrayList<Integer>();
        int before = ForgeHooksClient.mcc$get$renderPass();
        try {
            LegacyEntityRenderer.inPasses(Allocated.of(type), () -> drawn.add(ForgeHooksClient.mcc$get$renderPass()));
        } finally {
            ForgeHooksClient.mcc$set$renderPass(before);
        }
        return drawn;
    }

    @Test
    void eachEntityInItsPasses() throws Exception {
        assertEquals(List.of(0), passes(EntityPig.class));
        assertEquals(List.of(1), passes(Aura.class));
        assertEquals(List.of(0, 1), passes(Train.class));
        assertEquals(List.of(), passes(Seat.class));
    }
}
