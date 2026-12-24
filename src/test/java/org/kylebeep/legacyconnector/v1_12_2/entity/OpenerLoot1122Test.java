package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.LootCart1122;

/** The loot of a mod's cart is rolled for the player who opens it. */
class OpenerLoot1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.entities();
    }

    @Test
    void theCartIsToldWhoOpensIt() throws Exception {
        var cart = Allocated.of(LootCart1122.class);
        EntityPlayer player = Allocated.of(EntityPlayerMP.class);
        PlayerGuis1122.rollLoot(cart, player);
        assertEquals(1, cart.openers == null ? 0 : cart.openers.size());
        assertSame(player, List.copyOf(cart.openers).get(0));
    }
}
