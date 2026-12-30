package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Set;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.data.CompatComponents;
import testmod1710.LateNames1710.MachineItem;
import testmod1710.LateNames1710.Machines;

/** A block whose kinds get their names only after it was registered has a modern item for each of them once every mod has loaded. */
@org.junit.jupiter.api.extension.ExtendWith(org.kylebeep.legacyconnector.NumberTablesReset.class)
class LateNames1710Test {
    /** Registry, field and value of what {@link #boot} opened. */
    private static final java.util.List<Object[]> OPEN = new java.util.ArrayList<>();
    private static java.lang.reflect.Field loaded;

    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
        for (var registry : new Object[] {BuiltInRegistries.BLOCK, BuiltInRegistries.ITEM}) {
            for (String name : new String[] {"frozen", "unregisteredIntrusiveHolders"}) {
                var field = MappedRegistry.class.getDeclaredField(name);
                field.setAccessible(true);
                OPEN.add(new Object[] {registry, field, field.get(registry)});
            }
            ((MappedRegistry<?>) registry).unfreeze();
        }
        loaded = ItemBridge.class.getDeclaredField("allInitDone");
        loaded.setAccessible(true);
    }

    @AfterAll
    static void close() throws Exception {
        for (Object[] kept : OPEN) ((java.lang.reflect.Field) kept[1]).set(kept[0], kept[2]);
        OPEN.clear();
    }

    private boolean wasLoaded;

    @BeforeEach
    void loading() throws Exception {
        wasLoaded = loaded.getBoolean(null);
        loaded.setBoolean(null, false);
    }

    @AfterEach
    void restore() throws Exception {
        loaded.setBoolean(null, wasLoaded);
    }

    private static MachineItem register(String name) {
        Block block = new Machines(name);
        BlockBridge.register(block, MachineItem.class, name, "latenames", new Object[0]);
        return (MachineItem) ItemBridge.fromBlock(block);
    }

    /** What the platform does after every mod's postInit. */
    private static void everyModHasLoaded() {
        ItemBridge.markAllInitDone();
        ItemBridge.retryFailedDiscovery();
    }

    private static String idOf(MachineItem item, int meta) {
        return String.valueOf(BuiltInRegistries.ITEM.getKey(item.mcc$variants.get(meta)));
    }

    @Test
    void everyKindNamedAfterRegistrationHasAnItem() {
        MachineItem item = register("late_machine");
        assertEquals(Set.of(0), item.mcc$variants.keySet(), "none has a name yet");
        for (int meta : new int[] {0, 1, 9}) item.names.put(meta, "tile.late_kind" + (char) ('a' + meta));
        ItemStack early = new ItemStack(item, 2, 9); // a recipe of the mod's init
        String first = idOf(item, 0);
        everyModHasLoaded();
        assertEquals(Set.of(0, 1, 9), item.mcc$variants.keySet(), "the named kinds and no other");
        assertEquals(first, idOf(item, 0));
        assertEquals("latenames:late_kindj", idOf(item, 9));
        assertSame(item.mcc$variants.get(9), early.mcc$modern().getItem(), "the stack made before");
        assertNull(early.mcc$modern().get(CompatComponents.legacyMeta()));
        assertEquals(2, early.mcc$modern().getCount());
        assertEquals(9, early.getItemDamage());
    }

    @Test
    void aBlockThatNeverListsAnythingKeepsItsOneItem() {
        MachineItem item = register("never_listed");
        int before = BuiltInRegistries.ITEM.size();
        everyModHasLoaded();
        assertEquals(Set.of(0), item.mcc$variants.keySet());
        assertEquals(before, BuiltInRegistries.ITEM.size());
    }

    /** Two blocks of a mod name a kind the same and the id goes to the first one asked: the one that had an item for it before keeps it. */
    @Test
    void anItemThatGrewBeforeKeepsItsId() {
        MachineItem nothing = register("nothing_yet"), some = new Named().register();
        nothing.names.put(3, "tile.same_name");
        some.names.put(3, "tile.same_name");
        everyModHasLoaded();
        assertEquals(Set.of(0, 3), some.mcc$variants.keySet());
        assertEquals("latenames:same_name", idOf(some, 3));
        assertEquals(Set.of(0, 3), nothing.mcc$variants.keySet());
        assertNotEquals("latenames:same_name", idOf(nothing, 3));
    }

    /** A block whose item lists its first kind from the start. */
    private static final class Named {
        MachineItem register() {
            Block block = new Machines("some_named");
            BlockBridge.register(block, FirstNamed.class, "some_named", "latenames", new Object[0]);
            return (MachineItem) ItemBridge.fromBlock(block);
        }
    }

    public static class FirstNamed extends MachineItem {
        public FirstNamed(Block block) {
            super(block);
            names.put(0, "tile.some_first");
        }
    }
}
