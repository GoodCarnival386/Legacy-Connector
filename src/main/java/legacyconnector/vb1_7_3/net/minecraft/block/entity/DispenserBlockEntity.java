package legacyconnector.vb1_7_3.net.minecraft.block.entity;

import java.util.Random;

import legacyconnector.vb1_7_3.net.minecraft.entity.player.PlayerEntity;
import legacyconnector.vb1_7_3.net.minecraft.inventory.Inventory;
import legacyconnector.vb1_7_3.net.minecraft.item.ItemStack;
import legacyconnector.vb1_7_3.net.minecraft.nbt.NbtCompound;
import legacyconnector.vb1_7_3.net.minecraft.nbt.NbtList;

/**
 * Beta 1.7.3 {@code TileEntityDispenser}: nine slots saved as an {@code Items} list, named "Trap". For a dispenser of the game it is a
 * writable view ({@code BlockEntityViewsB173}), as the chest is.
 */
public class DispenserBlockEntity extends BlockEntity implements Inventory {
    private ItemStack[] inventory = new ItemStack[9];
    private Random random = new Random();

    public DispenserBlockEntity() {}

    @Override
    public void markDirty() {
        if (!org.kylebeep.legacyconnector.vb1_7_3.WorldGenWritesB173.generation()) super.markDirty();
        org.kylebeep.legacyconnector.vb1_7_3.BlockEntityViewsB173.flush(this);
    }

    @Override
    public int size() {
        return 9;
    }

    @Override
    public ItemStack getStack(int slot) {
        return inventory[slot];
    }

    @Override
    public ItemStack removeStack(int slot, int amount) {
        ItemStack stack = inventory[slot];
        if (stack == null) return null;
        ItemStack taken = stack;
        if (stack.count <= amount) {
            inventory[slot] = null;
        } else {
            taken = stack.split(amount);
            if (stack.count == 0) inventory[slot] = null;
        }
        markDirty();
        return taken;
    }

    /** One item of a filled slot picked at random, each filled slot with the same chance; null when all are empty. */
    public ItemStack getItemToDispense() {
        int chosen = -1, seen = 1;
        for (int slot = 0; slot < inventory.length; slot++) {
            if (inventory[slot] != null && random.nextInt(seen++) == 0) chosen = slot;
        }
        return chosen < 0 ? null : removeStack(chosen, 1);
    }

    @Override
    public void setStack(int slot, ItemStack stack) {
        inventory[slot] = stack;
        if (stack != null && stack.count > getMaxCountPerStack()) stack.count = getMaxCountPerStack();
        markDirty();
    }

    @Override
    public String getName() {
        return "Trap";
    }

    @Override
    public void readNbt(NbtCompound nbt) {
        super.readNbt(nbt);
        NbtList items = nbt.getList("Items");
        inventory = new ItemStack[size()];
        for (int i = 0; i < items.size(); i++) {
            NbtCompound item = (NbtCompound) items.get(i);
            int slot = item.getByte("Slot") & 0xFF;
            if (slot < inventory.length) inventory[slot] = new ItemStack(item);
        }
    }

    @Override
    public void writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        NbtList items = new NbtList();
        for (int i = 0; i < inventory.length; i++) {
            if (inventory[i] == null) continue;
            NbtCompound item = new NbtCompound();
            item.putByte("Slot", (byte) i);
            inventory[i].writeNbt(item);
            items.add(item);
        }
        nbt.put("Items", items);
    }

    @Override
    public int getMaxCountPerStack() {
        return 64;
    }

    /** Still this dispenser and the player within 8 blocks. */
    @Override
    public boolean canPlayerUse(PlayerEntity player) {
        if (world != null && world.getBlockEntity(x, y, z) != this) return false;
        return player.getSquaredDistance(x + 0.5, y + 0.5, z + 0.5) <= 64.0;
    }
}
