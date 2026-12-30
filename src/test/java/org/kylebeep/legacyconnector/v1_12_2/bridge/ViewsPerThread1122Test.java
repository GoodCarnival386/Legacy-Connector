package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * A stack's old tag is written back by the thread that edits it. The server's thread took the stacks of the player's screen too: a bag that was being
 * filled lost slots or stopped the game (#311).
 */
class ViewsPerThread1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        EnchantmentRules1122Test.bootstrap();
    }

    private static int slots(net.minecraft.world.item.ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? 0 : data.copyTag().getInt("Slots");
    }

    private static void onServer(Runnable work) throws InterruptedException {
        var thread = new Thread(net.neoforged.fml.util.thread.SidedThreadGroups.SERVER, work);
        thread.start();
        thread.join();
    }

    private static ItemStack edited(net.minecraft.world.item.ItemStack modern) {
        ItemStack bag = Stacks1122.view(modern);
        bag.setTagCompound(new NBTTagCompound());
        Stacks1122.flushViews();
        bag.getTagCompound().setInteger("Slots", 7);
        return bag;
    }

    @Test
    void theServerLeavesTheScreensStackAlone() throws Exception {
        var modern = new net.minecraft.world.item.ItemStack(Items.STICK);
        edited(modern);
        onServer(Stacks1122::flushViews);
        assertEquals(0, slots(modern), "written back by a thread that does not edit it");
        Stacks1122.flushViews();
        assertEquals(7, slots(modern));
    }

    @Test
    void theServersTickWritesWhatAWorkerLeft() throws Exception {
        var modern = new net.minecraft.world.item.ItemStack(Items.STICK);
        var worker = new Thread(() -> edited(modern));
        worker.start();
        worker.join();
        onServer(Stacks1122::flushViews);
        assertEquals(0, slots(modern));
        onServer(Stacks1122::flushTick);
        assertEquals(7, slots(modern), "a worker has no tick of its own");
    }
}
