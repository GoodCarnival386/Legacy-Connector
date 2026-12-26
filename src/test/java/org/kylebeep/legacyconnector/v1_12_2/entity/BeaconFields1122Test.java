package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_12_2.net.minecraft.init.MobEffects;
import legacyconnector.v1_12_2.net.minecraft.potion.Potion;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityBeacon;
import net.minecraft.world.inventory.BeaconMenu;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The game's beacon screen over a mod's own beacon: its choice reaches the beacon as 1.12.2's effect number and is shown as the modern one. */
class BeaconFields1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aChoiceGoesBothWays() {
        var beacon = new TileEntityBeacon();
        beacon.setField(0, 4);
        var fields = new PlayerGuis1122.BeaconFields(beacon);
        assertEquals(4, fields.get(0));
        assertEquals(0, fields.get(1));
        int haste = BeaconMenu.encodeEffect(net.minecraft.world.effect.MobEffects.DIG_SPEED);
        fields.set(1, haste);
        assertEquals(Potion.getIdFromPotion(MobEffects.HASTE), beacon.getField(1));
        assertEquals(haste, fields.get(1));
        fields.set(1, 0);
        assertEquals(0, fields.get(1));
    }
}
