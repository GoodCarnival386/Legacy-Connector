package org.kylebeep.legacyconnector.v1_13_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import org.junit.jupiter.api.Test;

class PlayerDrops1132Test {
    private static LivingDropsEvent death(List<ItemEntity> drops) {
        return new LivingDropsEvent(null, null, drops, true);
    }

    @Test
    void whatTheOldHandlerAddsIsDropped() {
        List<ItemEntity> drops = new ArrayList<>();
        LivingDropsEvent death = death(drops);
        PlayerDrops1132.relay(death, null, () -> 2, e -> {
            assertSame(drops, e.getDrops());
            assertEquals(2, e.getLootingLevel());
            assertTrue(e.isRecentlyHit());
            e.getDrops().add(null);
        });
        assertEquals(1, death.getDrops().size());
        assertFalse(death.isCanceled());
    }

    @Test
    void aCancelledOldEventCancelsTheDeathsDrops() {
        LivingDropsEvent death = death(new ArrayList<>());
        PlayerDrops1132.relay(death, null, () -> 0, e -> e.setCanceled(true));
        assertTrue(death.isCanceled());
    }

    @Test
    void aListenerOfTheLivingDropsGetsAPlayersDeathOnce() {
        IEventBus bus = BusBuilder.builder().build();
        int[] living = {0}, player = {0};
        bus.addListener(LivingDropsEvent.class, e -> living[0]++);
        bus.addListener(PlayerDrops1132.class, e -> player[0]++);
        bus.addListener(EventPriority.LOWEST, LivingDropsEvent.class, e -> PlayerDrops1132.relay(e, null, () -> 0, bus::post));
        bus.post(death(new ArrayList<>()));
        assertEquals(1, living[0]);
        assertEquals(1, player[0]);
    }
}
