package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityItem;
import legacyconnector.v1_12_2.net.minecraftforge.client.MinecraftForgeClient;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.12.2 drew an entity, and the second part of its renderer (renderMultipass), inside pass 0 and pass 1; renderers ask which one it is. */
class EntityPasses1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** An entity that is drawn in both passes, like one with a glow. */
    public static class Glowing extends EntityItem {
        public Glowing() {
            super((legacyconnector.v1_12_2.net.minecraft.world.World) null);
        }

        @Override
        public boolean shouldRenderInPass(int pass) {
            return true;
        }
    }

    private static List<Integer> passes(Class<? extends EntityItem> type) throws ReflectiveOperationException {
        List<Integer> seen = new ArrayList<>();
        LegacyEntityRenderer1122.inEachPass(Allocated.of(type), pass -> seen.add(MinecraftForgeClient.getRenderPass()));
        assertEquals(-1, MinecraftForgeClient.getRenderPass(), "no pass once the entity is drawn");
        return seen;
    }

    @Test
    void aRendererIsToldThePassItsEntityIsDrawnIn() throws ReflectiveOperationException {
        assertEquals(List.of(0), passes(EntityItem.class));
        assertEquals(List.of(0, 1), passes(Glowing.class));
    }
}
