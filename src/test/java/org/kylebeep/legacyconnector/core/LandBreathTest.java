package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.world.entity.player.Player;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** What a mod of 1.7.10 or 1.12.2 writes as a player's breath: kept under water, full again on land, as those versions' onEntityUpdate left it. */
class LandBreathTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    public static class Swimmer extends Player {
        int air;
        boolean alive;

        private Swimmer() {
            super(null, null, 0, null);
        }

        @Override public int getAirSupply() { return air; }
        @Override public void setAirSupply(int air) { this.air = air; }
        @Override public int getMaxAirSupply() { return 300; }
        @Override public boolean isAlive() { return alive; }
        @Override public boolean isSpectator() { return false; }
        @Override public boolean isCreative() { return false; }
    }

    public static class Old1122 extends legacyconnector.v1_12_2.net.minecraft.entity.Entity {
        boolean water;

        private Old1122() {
            super((legacyconnector.v1_12_2.net.minecraft.world.World) null);
        }

        @Override
        public boolean isInsideOfMaterial(legacyconnector.v1_12_2.net.minecraft.block.material.Material material) {
            return water && material == legacyconnector.v1_12_2.net.minecraft.block.material.Material.WATER;
        }

        @Override public void entityInit() {}
        @Override public void readEntityFromNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {}
        @Override public void writeEntityToNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {}
    }

    public static class Old1710 extends legacyconnector.v1_7_10.net.minecraft.entity.Entity {
        boolean water;

        private Old1710() {
            super((legacyconnector.v1_7_10.net.minecraft.world.World) null);
        }

        @Override
        public boolean isInsideOfMaterial(legacyconnector.v1_7_10.net.minecraft.block.material.Material material) {
            return water && material == legacyconnector.v1_7_10.net.minecraft.block.material.Material.water;
        }

        @Override public void entityInit() {}
        @Override public void readEntityFromNBT(legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound tag) {}
        @Override public void writeEntityToNBT(legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound tag) {}
    }

    private Swimmer player;

    @BeforeEach
    void player() throws ReflectiveOperationException {
        player = Allocated.of(Swimmer.class);
        player.alive = true;
        player.air = 300;
    }

    @Test
    void onLandTheBreathIsFullAndTheModReadsItsNumberForThatTick() throws ReflectiveOperationException {
        var old = Allocated.of(Old1122.class);
        old.mcc$entity = player;
        old.setAir(280);
        assertEquals(300, player.air);
        assertEquals(280, old.getAir());
        player.tickCount++;
        assertEquals(300, old.getAir());

        var older = Allocated.of(Old1710.class);
        older.mcc$entity = player;
        older.setAir(280);
        assertEquals(300, player.air);
        assertEquals(280, older.getAir());
        player.tickCount++;
        assertEquals(300, older.getAir());
    }

    @Test
    void underWaterTheNumberStays() throws ReflectiveOperationException {
        var old = Allocated.of(Old1122.class);
        old.mcc$entity = player;
        old.setAir(200);
        old.water = true;
        old.setAir(120);
        assertEquals(120, player.air);
        assertEquals(120, old.getAir());

        var older = Allocated.of(Old1710.class);
        older.mcc$entity = player;
        older.setAir(200);
        older.water = true;
        older.setAir(90);
        assertEquals(90, player.air);
        assertEquals(90, older.getAir());
    }

    @Test
    void aDeadPlayersBreathIsLeftAlone() {
        player.alive = false;
        LandBreath.put(player, 40, () -> false);
        assertEquals(40, player.air);
    }

    @Test
    void theWatcherAndEntityShareTheSameBreathAndWaterCheck() throws ReflectiveOperationException {
        var old = Allocated.of(Old1710.class);
        old.mcc$entity = player;
        var watcher = new legacyconnector.v1_7_10.net.minecraft.entity.DataWatcher(old);
        old.setAir(280);
        assertEquals(280, watcher.getWatchableObjectShort(1));
        watcher.updateObject(1, (short) 240);
        assertEquals(240, old.getAir());
        assertEquals(300, player.air);
        player.tickCount++;
        assertEquals(300, watcher.getWatchableObjectShort(1));
        old.water = true;
        watcher.updateObject(1, (short) 120);
        assertEquals(120, player.air);
        assertEquals(120, old.getAir());
    }
}
