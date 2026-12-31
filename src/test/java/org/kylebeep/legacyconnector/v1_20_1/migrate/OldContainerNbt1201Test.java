package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.Stream;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod's container is saved with 1.20.1's keys ({@code Count} a byte, {@code tag}), and read from a 1.20.1 world, an earlier version of the layer's and its own. */
class OldContainerNbt1201Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        MigrateContext.remember(HolderLookup.Provider.create(Stream.of(BuiltInRegistries.ITEM.asLookup(), BuiltInRegistries.DATA_COMPONENT_TYPE.asLookup())));
    }

    private static NonNullList<ItemStack> items() {
        NonNullList<ItemStack> list = NonNullList.withSize(3, ItemStack.EMPTY);
        list.set(1, stack());
        return list;
    }

    private static ItemStack stack() {
        ItemStack s = new ItemStack(Items.STICK, 7);
        CompoundTag tag = new CompoundTag();
        tag.putInt("mine", 5);
        ItemStackNbt.setTag(s, tag);
        return s;
    }

    private static void has(NonNullList<ItemStack> read, String form) {
        assertTrue(ItemStack.matches(stack(), read.get(1)), form + ": " + read.get(1) + read.get(1).getComponentsPatch());
        assertTrue(read.get(0).isEmpty() && read.get(2).isEmpty(), form);
    }

    @Test
    void aModsOwnReaderFindsItsKeys() {
        CompoundTag tag = MiscCompat.saveAllItems(new CompoundTag(), items());
        CompoundTag entry = tag.getList("Items", Tag.TAG_COMPOUND).getCompound(0);
        assertEquals(1, entry.getByte("Slot"));
        assertEquals("minecraft:stick", entry.getString("id"));
        assertTrue(entry.contains("Count", Tag.TAG_BYTE), entry.toString());
        assertEquals(7, entry.getByte("Count"));
        assertEquals(5, entry.getCompound("tag").getInt("mine"));
        assertTrue(!MiscCompat.saveAllItems(new CompoundTag(), NonNullList.withSize(1, ItemStack.EMPTY), false).contains("Items"));
        assertTrue(MiscCompat.saveAllItems(new CompoundTag(), NonNullList.withSize(1, ItemStack.EMPTY), true).contains("Items"));
    }

    @Test
    void everyFormIsRead() throws Exception {
        CompoundTag old = TagParser.parseTag("{Items:[{Slot:1b,id:\"minecraft:stick\",Count:7b,tag:{mine:5}}]}");
        CompoundTag host = ContainerHelper.saveAllItems(new CompoundTag(), items(), MigrateContext.provider());
        CompoundTag own = MiscCompat.saveAllItems(new CompoundTag(), items());
        for (CompoundTag form : new CompoundTag[] {old, host, own}) {
            NonNullList<ItemStack> read = NonNullList.withSize(3, ItemStack.EMPTY);
            MiscCompat.loadAllItems(form, read);
            has(read, form.toString());
        }
        // the game itself (a chest, a shulker box) reads what is written now
        NonNullList<ItemStack> read = NonNullList.withSize(3, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(own, read, MigrateContext.provider());
        has(read, "read by the game");
    }

    @Test
    void aSimpleContainersListToo() throws Exception {
        SimpleContainer c = new SimpleContainer(3);
        c.setItem(1, stack());
        ListTag list = GapCompat.containerCreateTag(c);
        assertEquals(1, list.size());
        assertEquals(7, list.getCompound(0).getByte("Count"));
        ListTag old = TagParser.parseTag("{l:[{id:\"minecraft:stick\",Count:7b,tag:{mine:5}}]}").getList("l", Tag.TAG_COMPOUND);
        for (ListTag form : new ListTag[] {list, old, c.createTag(MigrateContext.provider())}) {
            SimpleContainer read = new SimpleContainer(3);
            read.setItem(2, new ItemStack(Items.DIRT));
            GapCompat.containerFromTag(read, form);
            assertTrue(ItemStack.matches(stack(), read.getItem(0)), form + " " + read.getItem(0));
            assertTrue(read.getItem(2).isEmpty(), "cleared first");
        }
    }

    @Test
    void aModsOwnContainerFormIsKept() {
        boolean[] asked = new boolean[2];
        SimpleContainer own = new SimpleContainer(1) {
            @Override
            public ListTag createTag(HolderLookup.Provider p) {
                asked[0] = true;
                return new ListTag();
            }

            @Override
            public void fromTag(ListTag tag, HolderLookup.Provider p) {
                asked[1] = true;
            }
        };
        GapCompat.containerFromTag(own, GapCompat.containerCreateTag(own));
        assertTrue(asked[0] && asked[1]);
    }
}
