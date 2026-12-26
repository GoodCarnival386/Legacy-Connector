package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.inventory.Container;
import legacyconnector.v1_7_10.net.minecraft.inventory.InventoryBasic;
import legacyconnector.v1_7_10.net.minecraft.inventory.Slot;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import net.minecraft.core.NonNullList;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerSynchronizer;
import net.minecraft.world.level.GameType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.AServerPlayer;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** {@code EntityPlayerMP.sendContainerAndContentsToPlayer}: the open window is sent whole, then what the caller wants shown otherwise. */
class WindowResend1710Test {
    private static final class Window extends Container {
        Window(InventoryBasic inventory) {
            for (int i = 0; i < inventory.getSizeInventory(); i++) addSlotToContainer(new Slot(inventory, i, 0, 0));
        }

        @Override
        public boolean canInteractWith(EntityPlayer player) {
            return true;
        }
    }

    private static final class Menu extends AbstractContainerMenu {
        Menu() {
            super(null, 7);
        }

        @Override
        public net.minecraft.world.item.ItemStack quickMoveStack(Player player, int slot) {
            return net.minecraft.world.item.ItemStack.EMPTY;
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }
    }

    /** Keeps what would go to the client. */
    private static final class Line extends ServerGamePacketListenerImpl {
        List<Packet<?>> sent;

        private Line() {
            super(null, null, null, null);
        }

        @Override
        public void send(Packet<?> packet) {
            sent.add(packet);
        }
    }

    private final Menu menu = new Menu();
    private int whole;
    private Line line;
    private AServerPlayer modern;
    private EntityPlayerMP player;
    private Window window;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @BeforeEach
    void open() throws ReflectiveOperationException {
        modern = AServerPlayer.of(BlocksLevel.of(Map.of()), GameType.SURVIVAL);
        line = Allocated.of(Line.class);
        line.sent = new ArrayList<>();
        modern.connection = line;
        modern.containerMenu = menu;
        player = Allocated.of(EntityPlayerMP.class);
        Allocated.set(player, Entity.class, "mcc$entity", modern);
        var inventory = new InventoryBasic("two", true, 2);
        inventory.setInventorySlotContents(0, new ItemStack(Items.apple, 3));
        window = new Window(inventory);
        window.mcc$menu = menu;
        menu.setSynchronizer(new ContainerSynchronizer() {
            @Override
            public void sendInitialData(AbstractContainerMenu container, NonNullList<net.minecraft.world.item.ItemStack> items, net.minecraft.world.item.ItemStack carried, int[] data) {
                whole++;
            }

            @Override
            public void sendSlotChange(AbstractContainerMenu container, int slot, net.minecraft.world.item.ItemStack stack) {}

            @Override
            public void sendCarriedChange(AbstractContainerMenu container, net.minecraft.world.item.ItemStack stack) {}

            @Override
            public void sendDataChange(AbstractContainerMenu container, int id, int value) {}
        });
        whole = 0;
    }

    private static List<ItemStack> stacks(ItemStack first, ItemStack second) {
        var out = new ArrayList<ItemStack>();
        out.add(first);
        out.add(second);
        return out;
    }

    @Test
    void whatTheSlotsHoldIsSentOnce() {
        player.sendContainerAndContentsToPlayer(window, stacks(new ItemStack(Items.apple, 3), null));
        assertEquals(1, whole);
        assertEquals(List.of(), line.sent);
    }

    @Test
    void aStackTheSlotDoesNotHoldIsShownInIt() {
        player.sendContainerAndContentsToPlayer(window, stacks(new ItemStack(Items.apple, 3), new ItemStack(Items.apple, 9)));
        assertEquals(1, whole);
        assertEquals(1, line.sent.size());
        var shown = assertInstanceOf(ClientboundContainerSetSlotPacket.class, line.sent.get(0));
        assertEquals(7, shown.getContainerId());
        assertEquals(1, shown.getSlot());
        assertEquals(9, shown.getItem().getCount());
    }

    @Test
    void aWindowThatIsNotOpenIsNotSent() {
        modern.containerMenu = new Menu();
        player.sendContainerAndContentsToPlayer(window, stacks(new ItemStack(Items.apple, 9), null));
        assertEquals(0, whole);
        assertTrue(line.sent.isEmpty());
    }
}
