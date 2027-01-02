package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertFalse;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** An entity that is an {@code EntityLivingBase} and no {@code EntityLiving}, which the modern game runs as a mob. */
class PlainLivingEntity1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    abstract static class Craft extends EntityLivingBase {
        Craft() {
            super((legacyconnector.v1_7_10.net.minecraft.world.World) null);
        }
    }

    static final class Vehicle extends Craft {
        @Override
        public ItemStack getHeldItem() {
            return null;
        }

        @Override
        public ItemStack getEquipmentInSlot(int slot) {
            return null;
        }

        @Override
        public void setCurrentItemOrArmor(int slot, ItemStack stack) {
        }

        @Override
        public ItemStack[] getLastActiveItems() {
            return new ItemStack[0];
        }
    }

    private static LegacyMobHost host(Vehicle legacy) throws Exception {
        var host = Allocated.of(LegacyMobHost.class);
        // the host holds no legacy entity here, so the watcher has no client to send to
        Allocated.set(legacy, Entity.class, "mcc$entity", host);
        return host;
    }

    @Test
    void itNeverDespawns() throws Exception {
        var craft = Allocated.of(Vehicle.class);
        var host = host(craft);
        Allocated.set(host, LegacyMobHost.class, "legacy", craft);
        assertFalse(host.removeWhenFarAway(1.0E6));
        host.checkDespawn(); // asks neither the level nor the difficulty
    }
}
