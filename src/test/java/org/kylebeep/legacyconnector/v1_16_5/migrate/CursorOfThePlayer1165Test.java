package org.kylebeep.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** Up to 1.16.5 the stack on the cursor was the player's, whichever menu a mod clicked. */
class CursorOfThePlayer1165Test {
    private static final class Menu extends AbstractContainerMenu {
        Menu() {
            super(null, 0);
        }

        @Override
        public ItemStack quickMoveStack(Player player, int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }
    }

    @Test
    void aClickOnAnotherMenuUsesTheSameCursor() throws Exception {
        GameForTests.boot();
        Player player = Allocated.of(net.minecraft.server.level.ServerPlayer.class);
        Inventory inventory = new Inventory(player);
        Menu open = new Menu();
        Menu inner = new Menu();
        player.containerMenu = open;
        Misc1165.setCarried(inventory, new ItemStack(Items.PAPER, 3));
        Misc1165.lend(inner, open, player, () -> {
            assertEquals(3, inner.getCarried().getCount());
            assertSame(inner.getCarried(), Misc1165.getCarried(inventory));
            Misc1165.setCarried(inventory, new ItemStack(Items.DIRT, 5));
        });
        assertTrue(Misc1165.getCarried(inventory).is(Items.DIRT));
        assertSame(open.getCarried(), Misc1165.getCarried(inventory));
        assertTrue(inner.getCarried().isEmpty(), "the stack is in one place only");
        assertThrows(IllegalStateException.class, () -> Misc1165.lend(inner, open, player, () -> {
            throw new IllegalStateException();
        }));
        assertEquals(5, Misc1165.getCarried(inventory).getCount());
    }
}
