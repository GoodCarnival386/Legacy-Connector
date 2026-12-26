package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityItemFrame;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod's own item frame tells the clients what it shows: 1.7.10 kept the stack in data watcher slot 2 and the turn in slot 3. */
class OwnFrames1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static class Fancy extends EntityItemFrame {
        Fancy() {
            super((World) null);
        }
    }

    /** What a client's frame holds after the server's slots arrived. */
    private static void send(Fancy server, Fancy client) {
        client.getDataWatcher().mcc$fromTag(server.getDataWatcher().mcc$toTag());
    }

    @Test
    void theClientSeesTheItemItsTurnAndThatItIsGone() {
        Fancy server = new Fancy(), client = new Fancy();
        send(server, client);
        assertNull(client.getDisplayedItem());
        server.setDisplayedItem(new ItemStack(Items.iron_sword, 5, 7));
        server.setItemRotation(6);
        assertSame(server, server.getDisplayedItem().getItemFrame());
        send(server, client);
        assertNotNull(client.getDisplayedItem());
        assertSame(Items.iron_sword, client.getDisplayedItem().getItem());
        assertEquals(1, client.getDisplayedItem().mcc$count());
        assertEquals(7, client.getDisplayedItem().getItemDamage());
        assertEquals(2, client.getRotation());
        server.setDisplayedItem(null);
        send(server, client);
        assertNull(client.getDisplayedItem(), "taken out");
    }

    @Test
    void itIsSaved() {
        Fancy frame = new Fancy(), back = new Fancy();
        frame.setDisplayedItem(new ItemStack(Items.iron_sword, 1, 7));
        frame.setItemRotation(3);
        var tag = new NBTTagCompound();
        frame.writeEntityToNBT(tag);
        back.readEntityFromNBT(tag);
        assertEquals(7, back.getDisplayedItem().getItemDamage());
        assertEquals(3, back.getRotation());
    }
}
