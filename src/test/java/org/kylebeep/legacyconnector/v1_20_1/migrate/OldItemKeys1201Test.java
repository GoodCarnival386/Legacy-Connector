package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.loader.transform.OneCall1201;

/** Items in the data of the game's own block entities and entities, as an old mod reads and changes them. */
class OldItemKeys1201Test {
    private static final String BE = "net/minecraft/world/level/block/entity/BlockEntity", CT = "Lnet/minecraft/nbt/CompoundTag;", ENTITY = "net/minecraft/world/entity/Entity";

    @BeforeAll
    static void boot() {
        GameForTests.entities();
    }

    private static ChestBlockEntity chest() {
        return new ChestBlockEntity(BlockPos.ZERO, Blocks.CHEST.defaultBlockState());
    }

    @ParameterizedTest
    @ValueSource(strings = {"1.18.2", "1.20.1"})
    void theItemsOfAChestAreReadAndChangedByTheOldKeys(String version) {
        ChestBlockEntity chest = chest();
        ItemStack stack = new ItemStack(Items.STICK, 4);
        ItemStackNbt.getOrCreateTag(stack).putInt("mine", 3);
        stack.set(DataComponents.MAX_STACK_SIZE, 70); // has no old key
        chest.setItem(5, stack);
        chest.setItem(6, new ItemStack(Items.APPLE, 2));
        chest.setItem(7, new ItemStack(Items.DIRT, 9));
        for (String way : new String[] {"saveWithoutMetadata", "saveWithFullMetadata", "saveWithId"}) {
            CompoundTag tag = (CompoundTag) OneCall1201.virtual(version, BE, way, "()" + CT, chest);
            ListTag items = tag.getList("Items", 10);
            CompoundTag first = items.getCompound(0);
            assertEquals(5, first.getByte("Slot"), way);
            assertEquals(1, first.get("Count").getId(), way + ": a byte");
            assertEquals(4, first.getByte("Count"), way);
            assertEquals(3, first.getCompound("tag").getInt("mine"), way);
            assertFalse(items.getCompound(2).contains("tag"), way);

            first.putByte("Count", (byte) 11);
            first.getCompound("tag").putInt("mine", 8);
            items.getCompound(1).putByte("Count", (byte) 0);
            String handed = tag.toString();
            ChestBlockEntity read = chest();
            OneCall1201.virtual(version, BE, "load", "(" + CT + ")V", read, tag);
            assertEquals(11, read.getItem(5).getCount(), way);
            assertEquals(8, ItemStackNbt.getTag(read.getItem(5)).getInt("mine"), way);
            assertEquals(70, read.getItem(5).getMaxStackSize(), way);
            assertTrue(read.getItem(6).isEmpty(), way);
            assertEquals(9, read.getItem(7).getCount(), way);
            assertEquals(handed, tag.toString(), "the mod's tag is its own");
        }
    }

    @Test
    void dataOfAnOldWorldIsRead() throws Exception {
        ChestBlockEntity chest = chest();
        CompoundTag old = TagParser.parseTag("{Items:[{Slot:1b,id:\"minecraft:stick\",Count:6b,tag:{mine:2}},{Slot:2b,id:\"minecraft:dirt\",Count:120b}]}");
        OneCall1201.virtual("1.20.1", BE, "load", "(" + CT + ")V", chest, old);
        assertEquals(6, chest.getItem(1).getCount());
        assertEquals(2, ItemStackNbt.getTag(chest.getItem(1)).getInt("mine"));
        assertEquals(99, chest.getItem(2).getCount(), "all the game takes");
    }

    @Test
    void aModsOwnNumbersStay() throws Exception {
        for (String own : new String[] {"{a:{id:\"minecraft:stone\",Count:100000}}", "{a:{id:\"minecraft:stone\",count:5000}}", "{a:{id:\"minecraft:stone\",count:3L}}",
                "{a:{id:\"nomod:gone\",Count:1b}}", "{a:[{id:\"minecraft:stone\",level:2}],b:[1,2]}"}) {
            CompoundTag tag = TagParser.parseTag(own);
            assertSame(tag, OldItemKeys1201.shown(tag), own);
            assertSame(tag, OldItemKeys1201.present(tag), own);
        }
    }

    /** Holds one item, in the game's form. */
    public static class Holder extends Entity {
        ItemStack held;

        Holder() {
            super(null, null);
        }

        @Override
        public CompoundTag saveWithoutId(CompoundTag tag) {
            tag.put("Item", held.save(MigrateContext.provider()));
            return tag;
        }

        @Override
        public boolean save(CompoundTag tag) {
            saveWithoutId(tag);
            return true;
        }

        @Override
        public boolean saveAsPassenger(CompoundTag tag) {
            return save(tag);
        }

        @Override
        public void load(CompoundTag tag) {
            held = ItemStack.parseOptional(MigrateContext.provider(), tag.getCompound("Item"));
        }

        @Override
        protected void defineSynchedData(SynchedEntityData.Builder data) {}

        @Override
        protected void readAdditionalSaveData(CompoundTag tag) {}

        @Override
        protected void addAdditionalSaveData(CompoundTag tag) {}
    }

    @Test
    void theItemOfAnEntityIsToo() throws Exception {
        Holder entity = Allocated.of(Holder.class);
        entity.held = new ItemStack(Items.APPLE, 3);
        for (String way : new String[] {"saveWithoutId", "save", "saveAsPassenger"}) {
            CompoundTag tag = new CompoundTag();
            OneCall1201.virtual("1.20.1", ENTITY, way, "(" + CT + ")" + (way.equals("saveWithoutId") ? CT : "Z"), entity, tag);
            assertEquals(3, tag.getCompound("Item").getByte("Count"), way);
            tag.getCompound("Item").putByte("Count", (byte) 7);
            Holder read = Allocated.of(Holder.class);
            OneCall1201.virtual("1.20.1", ENTITY, "load", "(" + CT + ")V", read, tag);
            assertEquals(7, read.held.getCount(), way);
            assertTrue(read.held.is(Items.APPLE), way);
        }
    }
}
