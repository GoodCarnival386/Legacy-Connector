package org.kylebeep.legacyconnector.v1_12_2.bridge;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;

/**
 * The ore dictionary's lists by id, which also knows which ids can hold an item. Forge asks a table by item; walking every list for every question
 * takes many seconds when a mod asks for all block states of a big pack. The answer here is only a choice of ids to look at: it may name an id whose
 * list no longer has the item, never leave out one that has. Lists mods can change without the dictionary seeing it are always among them.
 * Hold the dictionary's lock.
 */
public final class OreIndex1122 extends AbstractList<NonNullList<ItemStack>> {
    private final List<NonNullList<ItemStack>> lists = new ArrayList<>();
    /** Ids by item; null when it has to be made anew. */
    private Map<Item, BitSet> byItem;
    /** Ids that are looked at for every item: a list of a mod's own, or a stack that has no item yet. */
    private final BitSet always = new BitSet();

    @Override
    public NonNullList<ItemStack> get(int id) {
        return lists.get(id);
    }

    @Override
    public int size() {
        return lists.size();
    }

    @Override
    public NonNullList<ItemStack> set(int id, NonNullList<ItemStack> list) {
        byItem = null;
        return lists.set(id, list);
    }

    @Override
    public void add(int id, NonNullList<ItemStack> list) {
        boolean last = id == lists.size();
        lists.add(id, list);
        if (last && byItem != null) index(id);
        else byItem = null;
    }

    @Override
    public NonNullList<ItemStack> remove(int id) {
        byItem = null;
        return lists.remove(id);
    }

    /** A stack was put in the id's list. */
    public void put(int id, ItemStack stack) {
        if (byItem != null) index(id, stack);
    }

    /** The ids whose lists can hold the item, in order. */
    public BitSet idsWith(Item item) {
        if (byItem == null) {
            byItem = new IdentityHashMap<>();
            always.clear();
            for (int id = 0; id < lists.size(); id++) index(id);
        }
        BitSet ids = (BitSet) always.clone();
        BitSet own = byItem.get(item);
        if (own != null) ids.or(own);
        return ids;
    }

    private void index(int id) {
        NonNullList<ItemStack> list = lists.get(id);
        if (!(list instanceof OreList1122 own) || own.wrapsAnother()) {
            always.set(id);
            return;
        }
        for (ItemStack stack : OreList1122.registered(list)) index(id, stack);
    }

    private void index(int id, ItemStack stack) {
        if (stack == null || stack.isEmpty()) always.set(id);
        else byItem.computeIfAbsent(stack.getItem(), k -> new BitSet()).set(id);
    }
}
