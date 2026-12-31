package legacyconnector.v1_7_10.minetweaker.mc1710.oredict;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import legacyconnector.v1_7_10.minetweaker.IUndoableAction;
import legacyconnector.v1_7_10.minetweaker.MineTweakerAPI;
import legacyconnector.v1_7_10.minetweaker.api.item.IIngredient;
import legacyconnector.v1_7_10.minetweaker.api.item.IItemStack;
import legacyconnector.v1_7_10.minetweaker.api.item.IngredientStack;
import legacyconnector.v1_7_10.minetweaker.api.minecraft.MineTweakerMC;
import legacyconnector.v1_7_10.minetweaker.api.oredict.IOreDictEntry;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraftforge.oredict.OreDictionary;

/** A name of the legacy ore dictionary, read live. Every change is an action, so a reload takes it back. */
public class MCOreDictEntry implements IOreDictEntry {
    private final int id;

    public MCOreDictEntry(Integer id) { this.id = id; }
    public MCOreDictEntry(String name) { this(OreDictionary.getOreID(name)); }

    @Override public String getName() { return OreDictionary.getOreName(id); }
    @Override public Object getInternal() { return getName(); }
    @Override public int getAmount() { return 1; }
    @Override public IIngredient amount(int amount) { return new IngredientStack(this, amount); }

    @Override
    public List<IItemStack> getItems() {
        List<IItemStack> out = new ArrayList<>();
        for (ItemStack stack : OreDictionary.getOres(id)) out.add(MineTweakerMC.getIItemStackWildcardSize(stack));
        return out;
    }

    @Override public boolean isEmpty() { return OreDictionary.getOres(id).isEmpty(); }

    @Override
    public IItemStack getFirstItem() {
        List<ItemStack> stacks = OreDictionary.getOres(id);
        return stacks.isEmpty() ? null : MineTweakerMC.getIItemStackWildcardSize(stacks.get(0));
    }

    @Override
    public boolean contains(IItemStack item) {
        for (ItemStack stack : OreDictionary.getOres(id)) if (MineTweakerMC.getIItemStackWildcardSize(stack).matches(item)) return true;
        return false;
    }

    @Override public boolean matches(IItemStack item) { return contains(item); }
    @Override public boolean matchesExact(IItemStack item) { return contains(item); }

    @Override
    public void add(IItemStack item) {
        ItemStack stack = MineTweakerMC.getItemStack(item);
        if (stack == null) return;
        String name = getName();
        change("Adding " + stack.getDisplayName() + " to ore dictionary entry " + name, "Removing " + stack.getDisplayName() + " from ore dictionary entry " + name, () -> List.of(stack), List::of);
    }

    @Override public void addItems(IItemStack[] items) { for (IItemStack item : items) add(item); }

    @Override
    public void addAll(IOreDictEntry other) {
        if (!(other instanceof MCOreDictEntry from)) {
            MineTweakerAPI.logError("not a valid entry");
            return;
        }
        change("Copying contents of ore dictionary entry " + from.getName() + " to " + getName(), "Removing contents of ore dictionary entry " + from.getName() + " from " + getName(),
                () -> OreDictionary.getOres(from.id), List::of);
    }

    @Override
    public void remove(IItemStack item) {
        for (ItemStack stack : OreDictionary.getOres(id)) {
            if (!item.matches(MineTweakerMC.getIItemStackWildcardSize(stack))) continue;
            change("Removing " + stack.getDisplayName() + " from ore dictionary entry " + getName(), "Restoring " + stack.getDisplayName() + " to ore dictionary entry " + getName(),
                    List::of, () -> List.of(stack));
            return;
        }
    }

    @Override public void removeItems(IItemStack[] items) { for (IItemStack item : items) remove(item); }

    @Override
    public void mirror(IOreDictEntry other) {
        if (!(other instanceof MCOreDictEntry from)) {
            MineTweakerAPI.logError("not a valid oredict entry");
            return;
        }
        change("Mirroring " + from.getName() + " to " + getName(), "Undoing mirror of " + from.getName() + " to " + getName(), () -> OreDictionary.getOres(from.id), () -> OreDictionary.getOres(id));
    }

    /** Takes some stacks out of the entry and puts others in; undone by setting the entry back to what it held. */
    private void change(String what, String back, Supplier<List<ItemStack>> in, Supplier<List<ItemStack>> out) {
        String name = getName();
        MineTweakerAPI.apply(new IUndoableAction() {
            private List<ItemStack> before = List.of();

            @Override
            public void apply() {
                before = OreDictionary.mcc$registered(name);
                List<ItemStack> more = List.copyOf(in.get()), less = List.copyOf(out.get());
                OreDictionary.mcc$unregister(name, less);
                for (ItemStack stack : more) OreDictionary.registerOre(name, stack);
            }

            @Override
            public void undo() {
                OreDictionary.mcc$unregister(name, OreDictionary.mcc$registered(name));
                for (ItemStack stack : before) OreDictionary.registerOre(name, stack);
            }

            @Override public boolean canUndo() { return true; }
            @Override public String describe() { return what; }
            @Override public String describeUndo() { return back; }
            @Override public Object getOverrideKey() { return null; }
        });
    }

    @Override public String toString() { return "<ore:" + getName() + ">"; }
    @Override public int hashCode() { return id; }
    @Override public boolean equals(Object other) { return other instanceof MCOreDictEntry entry && entry.id == id; }
}
