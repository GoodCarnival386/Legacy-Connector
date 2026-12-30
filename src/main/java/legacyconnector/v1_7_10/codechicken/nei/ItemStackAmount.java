package legacyconnector.v1_7_10.codechicken.nei;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import legacyconnector.v1_7_10.codechicken.nei.recipe.StackInfo;
import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;
import legacyconnector.v1_7_10.net.minecraft.inventory.Slot;
import legacyconnector.v1_7_10.net.minecraft.inventory.SlotCrafting;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;

/** How many there are of each item, in the order they were first met; amounts of the same item add up. */
public class ItemStackAmount {
    private final Map<NBTTagCompound, Long> amounts = new LinkedHashMap<>();

    /** The item without its amount, null for no item. */
    private static NBTTagCompound key(ItemStack stack) {
        return stack == null || stack.getItem() == null ? null : StackInfo.itemStackToNBT(stack, false);
    }

    public void putAll(ItemStackAmount other) {
        other.amounts.forEach((item, amount) -> amounts.merge(item, amount, Long::sum));
    }

    public void addAll(Iterable<ItemStack> stacks) {
        for (ItemStack stack : stacks) add(stack);
    }

    public void add(ItemStack stack) {
        if (stack != null) add(stack, (long) StackInfo.getAmount(stack));
    }

    public void add(ItemStack stack, Long amount) {
        NBTTagCompound key = key(stack);
        if (key != null) amounts.merge(key, amount, Long::sum);
    }

    public Long get(ItemStack stack) {
        NBTTagCompound key = key(stack);
        return key == null ? null : amounts.get(key);
    }

    public void put(ItemStack stack, long amount) {
        NBTTagCompound key = key(stack);
        if (key != null) amounts.put(key, amount);
    }

    public long getOrDefault(ItemStack stack, long otherwise) {
        Long amount = get(stack);
        return amount == null ? otherwise : amount;
    }

    public boolean contains(ItemStack stack) {
        return get(stack) != null;
    }

    public void clear() {
        amounts.clear();
    }

    public Long remove(ItemStack stack) {
        NBTTagCompound key = key(stack);
        return key == null ? null : amounts.remove(key);
    }

    public boolean removeIf(Predicate<Map.Entry<NBTTagCompound, Long>> filter) {
        return amounts.entrySet().removeIf(filter);
    }

    public Set<Map.Entry<NBTTagCompound, Long>> entrySet() {
        return amounts.entrySet();
    }

    public List<ItemStack> values() {
        List<ItemStack> out = new ArrayList<>();
        amounts.forEach((item, amount) -> out.add(StackInfo.loadFromNBT(item, Math.max(0, amount))));
        return out;
    }

    public Map<Item, List<ItemStack>> groupByItem() {
        Map<Item, List<ItemStack>> out = new HashMap<>();
        for (ItemStack stack : values()) out.computeIfAbsent(stack.getItem(), i -> new ArrayList<>()).add(stack);
        return out;
    }

    public int size() {
        return amounts.size();
    }

    public boolean isEmpty() {
        return amounts.isEmpty();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ItemStackAmount other && amounts.equals(other.amounts);
    }

    @Override
    public int hashCode() {
        return amounts.hashCode();
    }

    public static ItemStackAmount of(ItemStackAmount other) {
        ItemStackAmount out = new ItemStackAmount();
        out.amounts.putAll(other.amounts);
        return out;
    }

    public static ItemStackAmount of(Iterable<ItemStack> stacks) {
        ItemStackAmount out = new ItemStackAmount();
        out.addAll(stacks);
        return out;
    }

    /** What the player can take out of the slots of the window. */
    public static ItemStackAmount of(GuiContainer gui) {
        return of(NEIClientUtils.mcc$takeable(gui));
    }
}
