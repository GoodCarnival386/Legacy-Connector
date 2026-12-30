package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The entity flags the game itself never used (2, 6 and 7) belong to the mod's entity: what it sets stays set, and goes to the clients. */
class OwnEntityFlags1710Test {
    private static final class Cart extends Entity {
        Cart() {
            super((legacyconnector.v1_7_10.net.minecraft.world.World) null);
        }

        @Override
        public void entityInit() {}

        @Override
        public void readEntityFromNBT(NBTTagCompound tag) {}

        @Override
        public void writeEntityToNBT(NBTTagCompound tag) {}

        boolean flag(int f) {
            return getFlag(f);
        }

        void flag(int f, boolean on) {
            setFlag(f, on);
        }
    }

    @Test
    void aFlagOfTheModsOwnIsKept() {
        GameForTests.entities();
        Cart cart = new Cart();
        cart.mcc$entity = new net.minecraft.world.entity.Marker(net.minecraft.world.entity.EntityType.MARKER, null);
        cart.flag(6, true);
        assertTrue(cart.flag(6), "it was lost, the modern entity has no such state");
        cart.flag(1, true);
        assertTrue(cart.flag(6) && cart.flag(1), "one flag set after another");
        assertEquals(1 << 6, cart.getDataWatcher().mcc$toTag().getByte("0"), "the client gets the mod's flags, the game sends its own");
        Cart client = new Cart();
        client.mcc$entity = new net.minecraft.world.entity.Marker(net.minecraft.world.entity.EntityType.MARKER, null);
        client.getDataWatcher().mcc$fromTag(cart.getDataWatcher().mcc$toTag());
        assertTrue(client.flag(6));
        cart.flag(6, false);
        client.getDataWatcher().mcc$fromTag(cart.getDataWatcher().mcc$toTag());
        assertFalse(cart.flag(6) || client.flag(6));
    }
}
