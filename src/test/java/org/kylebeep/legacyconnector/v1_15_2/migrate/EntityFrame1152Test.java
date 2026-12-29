package org.kylebeep.legacyconnector.v1_15_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.common.collect.ImmutableList;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

class EntityFrame1152Test {
    @Test
    void matchesTheEntityRendererWhenFrozenAndStepping() throws Exception {
        GameForTests.boot();
        var field = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        var unsafe = (sun.misc.Unsafe) field.get(null);
        var mob = (ArmorStand) unsafe.allocateInstance(ArmorStand.class);
        var player = (RemotePlayer) unsafe.allocateInstance(RemotePlayer.class);
        var ridden = (ArmorStand) unsafe.allocateInstance(ArmorStand.class);
        var passengers = Entity.class.getDeclaredField("passengers");
        passengers.setAccessible(true);
        passengers.set(mob, ImmutableList.of());
        passengers.set(player, ImmutableList.of());
        passengers.set(ridden, ImmutableList.of(player));
        var rates = new TickRateManager();
        var timer = new DeltaTracker.Timer(20F, 0L, ms -> ms);
        timer.advanceTime(25L, true);
        assertEquals(0.5F, Client1152.entityFrame(mob, rates, timer));

        rates.setFrozen(true);
        rates.tick();
        timer.updateFrozenState(true);
        assertEquals(1F, Client1152.entityFrame(mob, rates, timer));
        assertEquals(0.5F, Client1152.entityFrame(player, rates, timer));
        assertEquals(0.5F, Client1152.entityFrame(ridden, rates, timer));

        rates.setFrozenTicksToRun(1);
        rates.tick();
        timer.updateFrozenState(false);
        assertEquals(0.5F, Client1152.entityFrame(mob, rates, timer));
    }
}