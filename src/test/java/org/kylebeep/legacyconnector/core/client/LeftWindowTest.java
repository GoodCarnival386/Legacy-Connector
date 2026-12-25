package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.InventoryMenu;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** The inventory shown straight from a mod's window (an inventory tab) is the player's open window again. */
class LeftWindowTest {
    private LocalPlayer player;
    private InventoryMenu own;
    private Object before;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @BeforeEach
    void client() throws ReflectiveOperationException {
        player = Allocated.of(LocalPlayer.class);
        own = Allocated.of(InventoryMenu.class);
        Allocated.set(player, Player.class, "inventoryMenu", own);
        player.containerMenu = own;
        Minecraft mc = Allocated.of(Minecraft.class);
        mc.player = player;
        before = instance().get(null);
        instance().set(null, mc);
    }

    @AfterEach
    void restore() throws ReflectiveOperationException {
        instance().set(null, before);
    }

    private static java.lang.reflect.Field instance() throws ReflectiveOperationException {
        var f = Minecraft.class.getDeclaredField("instance");
        f.setAccessible(true);
        return f;
    }

    private static <T extends AbstractContainerScreen<?>> T screen(Class<T> type, AbstractContainerMenu menu) throws ReflectiveOperationException {
        T screen = Allocated.of(type);
        Allocated.set(screen, AbstractContainerScreen.class, "menu", menu);
        return screen;
    }

    private List<Integer> leave(AbstractContainerMenu left) {
        List<Integer> closed = new ArrayList<>();
        LeftWindow.leave(player, left, packet -> closed.add(packet.getContainerId()));
        return closed;
    }

    @Test
    void inventoryIsOpenAgainAndTheServerClosesTheWindow() {
        var window = ChestMenu.threeRows(7, new Inventory(null));
        player.containerMenu = window;
        assertEquals(List.of(7), leave(window));
        assertSame(own, player.containerMenu);
    }

    @Test
    void windowOnlyTheClientKnowsIsNotClosedOnTheServer() {
        var window = ChestMenu.threeRows(0, new Inventory(null));
        player.containerMenu = window;
        assertEquals(List.of(), leave(window));
        assertSame(own, player.containerMenu);
    }

    @Test
    void anotherOpenWindowStays() {
        var open = ChestMenu.threeRows(8, new Inventory(null));
        player.containerMenu = open;
        assertEquals(List.of(), leave(ChestMenu.threeRows(7, new Inventory(null))));
        assertEquals(List.of(), leave(null));
        assertSame(open, player.containerMenu);
        player.containerMenu = own;
        assertEquals(List.of(), leave(own));
    }

    @Test
    void onlyThePlayersOwnInventoryCounts() throws ReflectiveOperationException {
        assertTrue(LeftWindow.showsInventory(screen(InventoryScreen.class, own)));
        assertTrue(LeftWindow.showsInventory(screen(CreativeModeInventoryScreen.class, null)));
        assertFalse(LeftWindow.showsInventory(screen(InventoryScreen.class, Allocated.of(InventoryMenu.class))));
        assertFalse(LeftWindow.showsInventory(screen(ContainerScreen.class, own)));
        assertFalse(LeftWindow.showsInventory(null));
    }

    @Test
    void leavesWithoutAConnection() {
        var window = ChestMenu.threeRows(7, new Inventory(null));
        player.containerMenu = window;
        LeftWindow.leave(window);
        assertSame(own, player.containerMenu);
    }
}
