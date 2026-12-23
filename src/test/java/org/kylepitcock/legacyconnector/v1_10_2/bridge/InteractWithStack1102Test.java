package org.kylepitcock.legacyconnector.v1_10_2.bridge;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testmod1122.ClickingPlayer;

/** {@code EntityPlayer.interact(entity, stack, hand)} up to 1.10.2: the click is made with the stack passed. */
class InteractWithStack1102Test {
    @BeforeAll
    static void boot() {
        org.kylepitcock.legacyconnector.GameForTests.boot();
    }

    private static ItemStack stick() {
        return new ItemStack(Item.getByNameOrId("minecraft:stick"));
    }

    @Test
    void theHeldStackIsClickedWithAsItIs() throws Exception {
        ItemStack held = stick();
        ClickingPlayer p = ClickingPlayer.of(held);
        Redirects1102.interact(p, null, held, EnumHand.MAIN_HAND);
        assertSame(held, p.seen);
        assertSame(held, p.held);
    }

    @Test
    void anotherStackIsInTheHandForTheClickOnly() throws Exception {
        ItemStack held = stick(), passed = stick();
        ClickingPlayer p = ClickingPlayer.of(held);
        Redirects1102.interact(p, null, passed, EnumHand.MAIN_HAND);
        assertSame(passed, p.seen);
        assertSame(held, p.held);
    }

    @Test
    void whatTheEntityPutInTheHandStays() throws Exception {
        ItemStack given = stick();
        ClickingPlayer p = ClickingPlayer.of(stick());
        p.click = s -> given;
        Redirects1102.interact(p, null, stick(), EnumHand.MAIN_HAND);
        assertSame(given, p.held);
    }

    @Test
    void noStackIsAnEmptyHand() throws Exception {
        ItemStack held = stick();
        ClickingPlayer p = ClickingPlayer.of(held);
        Redirects1102.interact(p, null, null, EnumHand.MAIN_HAND);
        assertTrue(p.seen.isEmpty());
        assertSame(held, p.held);
    }
}
