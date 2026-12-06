package org.kylepitcock.legacyconnector.compat.mods.ports;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.inventory.InventoryCrafting;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;

/** MOD-SPECIFIC: runtime side of the RotaryCraft fixes ({@code loader/.../compat/ports/RotaryCraftFixes}). */
public final class RotaryCraftHooks {
    private RotaryCraftHooks() {}

    /** ItemEnginePlacer tooltip: the damage line only for a damaged engine. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static boolean damageLine(List list, Object line, int damage) {
        return damage > 0 && list.add(line);
    }

    /** ItemMulti: a belt or chain used on no hub forgets the stored hub ("end1"), nothing else. */
    public static void clearHub(ItemStack stack) {
        NBTTagCompound tag = ItemStack.mcc$get$stackTagCompound(stack);
        if (tag == null) return;
        tag.removeTag("end1");
        if (tag.hasNoTags()) ItemStack.mcc$set$stackTagCompound(stack, null);
    }

    /** Meat grinder: sheep give mutton (DragonAPI's food table predates it). */
    public static ItemStack foodItem(ItemStack food, Object living) {
        if (food != null || !(living instanceof Entity e) || !(e.mcc$entity() instanceof net.minecraft.world.entity.animal.Sheep)) return food;
        return ItemStack.mcc$wrap(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.MUTTON));
    }

    /**
     * Reservoir combining: the second reservoir stays in the grid, empty (the recipe's crafting remainder). 1.7.10 tagged the result and
     * handed it back from an ItemCraftedEvent, which automated crafting never posts. {@code basicItem} is the recipe's empty reservoir.
     */
    public static ItemStack[] reservoirRemainder(Object recipe, InventoryCrafting grid) {
        ItemStack[] out = new ItemStack[grid.getSizeInventory()];
        int filled = 0, last = -1;
        for (int i = 0; i < out.length; i++) {
            if (grid.getStackInSlot(i) == null) continue;
            filled++;
            last = i;
        }
        if (filled == 2 && Reflect.get(recipe, "basicItem") instanceof ItemStack empty) out[last] = empty.copy();
        return out;
    }
}
