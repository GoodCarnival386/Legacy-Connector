package legacyconnector.vb1_7_3.net.minecraft.entity.player;

import legacyconnector.vb1_7_3.net.minecraft.inventory.Inventory;
import legacyconnector.vb1_7_3.net.minecraft.item.ItemStack;

/** Beta 1.7.3 {@code InventoryPlayer}: 36 main slots (0-8 the hotbar) and 4 armour slots. */
public class PlayerInventory implements Inventory {
    public ItemStack[] main = new ItemStack[36];
    public ItemStack[] armor = new ItemStack[4];
    public int selectedSlot;
    public PlayerEntity player;
    /**
     * Beta's {@code inventoryChanged}: set by {@link #markDirty()}, cleared only by whoever polls it. Here the game changes the slots without
     * asking this object, so the player's view sets it as well when it finds a slot changed. Volatile: sorters poll it from a thread of their own.
     */
    public volatile boolean dirty;
    private ItemStack cursorStack;

    public ItemStack getCursorStack() { return cursorStack; }
    public void setCursorStack(ItemStack stack) { cursorStack = stack; }

    public PlayerInventory(PlayerEntity player) {
        this.player = player;
    }

    public ItemStack getSelectedItem() {
        return selectedSlot >= 0 && selectedSlot < 9 ? main[selectedSlot] : null;
    }

    /** The slots as Beta saved them: main from 0, armor from 100. */
    public legacyconnector.vb1_7_3.net.minecraft.nbt.NbtList writeNbt(legacyconnector.vb1_7_3.net.minecraft.nbt.NbtList list) {
        mcc$write(list, main, 0);
        mcc$write(list, armor, 100);
        return list;
    }

    private static void mcc$write(legacyconnector.vb1_7_3.net.minecraft.nbt.NbtList list, ItemStack[] stacks, int from) {
        for (int i = 0; i < stacks.length; i++) {
            if (stacks[i] == null) continue;
            var tag = new legacyconnector.vb1_7_3.net.minecraft.nbt.NbtCompound();
            tag.putByte("Slot", (byte) (from + i));
            stacks[i].writeNbt(tag);
            list.add(tag);
        }
    }

    public void readNbt(legacyconnector.vb1_7_3.net.minecraft.nbt.NbtList list) {
        java.util.Arrays.fill(main, null); // the arrays stay: the player's native inventory is read through them
        java.util.Arrays.fill(armor, null);
        for (int i = 0; i < list.size(); i++) {
            var tag = (legacyconnector.vb1_7_3.net.minecraft.nbt.NbtCompound) list.get(i);
            int slot = tag.getByte("Slot") & 255;
            ItemStack stack = new ItemStack(tag);
            if (stack.getItem() == null) continue;
            if (slot < main.length) main[slot] = stack;
            if (slot >= 100 && slot < armor.length + 100) armor[slot - 100] = stack;
        }
    }

    /** Beta's {@code dropAllItems}: thrown about, as when the player dies. */
    public void dropInventory() {
        for (ItemStack[] stacks : new ItemStack[][] {main, armor}) {
            for (int i = 0; i < stacks.length; i++) {
                if (stacks[i] == null) continue;
                player.dropItem(stacks[i], true);
                stacks[i] = null;
            }
        }
    }

    public int getAttackDamage(legacyconnector.vb1_7_3.net.minecraft.entity.Entity target) {
        ItemStack held = getStack(selectedSlot);
        return held == null ? 1 : held.getAttackDamage(target);
    }

    /** Beta's {@code canHarvestBlock}. */
    public boolean isUsingEffectiveTool(legacyconnector.vb1_7_3.net.minecraft.block.Block block) {
        if (block.material.isHandHarvestable()) return true;
        ItemStack held = getStack(selectedSlot);
        return held != null && held.isSuitableFor(block);
    }

    public void damageArmor(int amount) {
        for (int i = 0; i < armor.length; i++) {
            if (armor[i] == null || !(armor[i].getItem() instanceof legacyconnector.vb1_7_3.net.minecraft.item.ArmorItem)) continue;
            armor[i].damage(amount, player);
            if (armor[i].count != 0) continue;
            armor[i].onRemoved(player);
            armor[i] = null;
        }
    }

    /** MCP {@code consumeInventoryItem}: one item of that id less. */
    public boolean remove(int itemId) {
        for (int i = 0; i < main.length; i++) {
            if (main[i] != null && main[i].itemId == itemId) {
                if (--main[i].count <= 0) main[i] = null;
                return true;
            }
        }
        return false;
    }

    public boolean addStack(ItemStack stack) {
        if (stack == null) return false;
        for (int i = 0; i < main.length && stack.count > 0; i++) {
            ItemStack s = main[i];
            if (s != null && s.itemId == stack.itemId && s.getDamage() == stack.getDamage() && s.count < s.getMaxCount()
                    && org.kylebeep.legacyconnector.vb1_7_3.StacksB173.sameComponents(s, stack)) {
                int moved = Math.min(stack.count, s.getMaxCount() - s.count);
                s.count += moved;
                stack.count -= moved;
            }
        }
        for (int i = 0; i < main.length && stack.count > 0; i++) {
            if (main[i] == null) {
                main[i] = stack.copy();
                stack.count = 0;
            }
        }
        return stack.count == 0;
    }

    @Override
    public ItemStack removeStack(int slot, int amount) {
        ItemStack[] array = slot >= main.length ? armor : main;
        int i = slot >= main.length ? slot - main.length : slot;
        if (array[i] == null) return null;
        if (array[i].count <= amount) {
            ItemStack s = array[i];
            array[i] = null;
            return s;
        }
        ItemStack s = array[i].split(amount);
        if (array[i].count == 0) array[i] = null;
        return s;
    }

    @Override
    public void setStack(int slot, ItemStack stack) {
        if (slot >= main.length) armor[slot - main.length] = stack;
        else main[slot] = stack;
    }

    @Override
    public int size() {
        return main.length + 4;
    }

    @Override
    public ItemStack getStack(int slot) {
        return slot >= main.length ? armor[slot - main.length] : main[slot];
    }

    public ItemStack getArmorStack(int slot) {
        return armor[slot];
    }

    @Override
    public String getName() {
        return "Inventory";
    }

    @Override
    public int getMaxCountPerStack() {
        return 64;
    }

    @Override
    public void markDirty() { dirty = true; }

    /**
     * Beta's {@code getTotalArmorValue}: the protection of the worn pieces less what is worn off, 0 to 20. Whole number arithmetic as Beta's,
     * so any wear at all lowers a full suit from 20 to 19.
     */
    public int getTotalArmorDurability() {
        int protection = 0, left = 0, full = 0;
        for (ItemStack piece : armor) {
            if (piece == null || !(piece.getItem() instanceof legacyconnector.vb1_7_3.net.minecraft.item.ArmorItem item)) continue;
            int max = piece.getMaxDamage();
            left += max - piece.getDamage2();
            full += max;
            protection += item.maxProtection;
        }
        return full == 0 ? 0 : (protection - 1) * left / full + 1;
    }

    @Override
    public boolean canPlayerUse(PlayerEntity player) {
        return !this.player.dead && player.getSquaredDistance(this.player.x, this.player.y, this.player.z) <= 64.0;
    }
    /** Beta's {@code getStrVsBlock}: the mining speed of the held stack (1 for bare hands). */
    public float getStrengthOnBlock(legacyconnector.vb1_7_3.net.minecraft.block.Block block) {
        ItemStack held = getSelectedItem();
        return held == null || held.getItem() == null ? 1.0F : held.getItem().getStrVsBlock(held, block, 0);
    }
    /** Beta's {@code changeCurrentItem(int)}: scrolls the hotbar selection by the wheel delta. */
    public void scrollInHotbar(int delta) {
        if (delta > 0) delta = 1;
        if (delta < 0) delta = -1;
        selectedSlot -= delta;
        while (selectedSlot < 0) selectedSlot += 9;
        while (selectedSlot >= 9) selectedSlot -= 9;
    }
    /** Beta's {@code setCurrentItem(int, boolean)}: selects the hotbar slot (the creative-style search for an item id is not modelled). */
    public void setHeldItem(int slot, boolean search) { if (slot >= 0 && slot < 9) selectedSlot = slot; }
    /** Beta's {@code decrementAnimations()}: stack animation counters tick down; stacks keep none here. */
    public void inventoryTick() {}
}
