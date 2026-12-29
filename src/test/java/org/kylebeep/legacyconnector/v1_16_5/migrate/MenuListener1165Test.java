package org.kylebeep.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.NonNullList;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** A 1.16 menu listener hears all contents of the menu when it is added. */
class MenuListener1165Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static final class Menu extends AbstractContainerMenu {
        Menu(SimpleContainer items) {
            super(null, 0);
            for (int i = 0; i < items.getContainerSize(); i++) addSlot(new Slot(items, i, 0, 0));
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

    private static class Plain implements ContainerListener {
        @Override
        public void slotChanged(AbstractContainerMenu menu, int slot, ItemStack stack) {
        }

        @Override
        public void dataChanged(AbstractContainerMenu menu, int index, int value) {
        }
    }

    private static final class Old extends Plain {
        final List<String> heard = new ArrayList<>();

        public void refreshContainer(AbstractContainerMenu menu, NonNullList<ItemStack> items) {
            for (ItemStack s : items) heard.add(s.getItem() + " " + s.getCount());
        }
    }

    @Test
    void anOldListenerHearsEverySlot() {
        Menu menu = new Menu(new SimpleContainer(new ItemStack(Items.APPLE, 3), ItemStack.EMPTY));
        Old old = new Old();
        BlockItem1165.tell(BlockItem1165.ownRefresh(Old.class), old, menu);
        assertEquals(List.of("minecraft:apple 3", "minecraft:air 0"), old.heard);
    }

    /** A listener without the method, and one that has it but comes from no mod of those versions, hear nothing. */
    @Test
    void othersHearNothing() {
        Menu menu = new Menu(new SimpleContainer(new ItemStack(Items.APPLE, 3)));
        assertTrue(BlockItem1165.ownRefresh(Plain.class).isEmpty());
        BlockItem1165.listenerAdded(new Plain(), menu);
        Old modern = new Old();
        BlockItem1165.listenerAdded(modern, menu);
        assertEquals(List.of(), modern.heard);
    }

    /** The place MenuListener1165Mixin injects at; it is optional there, so a changed game must fail here. */
    @Test
    void theGamesMethodIsShapedAsTheMixinExpects() throws Exception {
        ClassNode menu = new ClassNode();
        try (InputStream in = AbstractContainerMenu.class.getResourceAsStream("AbstractContainerMenu.class")) {
            new ClassReader(in).accept(menu, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        List<String> calls = new ArrayList<>();
        for (AbstractInsnNode n : menu.methods.stream().filter(m -> m.name.equals("addSlotListener")).findFirst().orElseThrow().instructions) {
            if (n instanceof MethodInsnNode m) calls.add(m.name);
        }
        assertEquals(List.of("contains", "add", "broadcastChanges"), calls);
    }
}
