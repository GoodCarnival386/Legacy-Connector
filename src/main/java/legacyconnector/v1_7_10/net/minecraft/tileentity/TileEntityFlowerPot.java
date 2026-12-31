package legacyconnector.v1_7_10.net.minecraft.tileentity;

import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;

/**
 * A flower pot's plant (item and metadata), saved as "Item" (id) and "Data". A modern flower pot is a block per plant and has
 * no block entity, so for a vanilla pot this is a view: the plant is read from the potted block, and {@link #func_145964_a}
 * swaps the pot block for the one holding the new plant.
 */
public class TileEntityFlowerPot extends TileEntity implements org.kylebeep.legacyconnector.core.flatten.ToldByTile.OfBlock {
    private Item flowerPotItem;
    private int flowerPotData;
    /** The modern flower pot this views; null for a standalone tile entity. */
    private final net.minecraft.world.level.LevelAccessor mcc$level;
    private final net.minecraft.core.BlockPos mcc$pos;

    public TileEntityFlowerPot() {
        this.mcc$level = null;
        this.mcc$pos = null;
    }

    public TileEntityFlowerPot(Item item, int data) {
        this();
        this.flowerPotItem = item;
        this.flowerPotData = data;
    }

    /** View of the vanilla flower pot at a position. */
    public TileEntityFlowerPot(net.minecraft.world.level.LevelAccessor level, net.minecraft.core.BlockPos pos) {
        this.mcc$level = level;
        this.mcc$pos = pos.immutable();
        mcc$from(level.getBlockState(pos));
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("Item", flowerPotItem == null ? 0 : Item.getIdFromItem(flowerPotItem));
        tag.setInteger("Data", flowerPotData);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        this.flowerPotItem = Item.getItemById(tag.getInteger("Item"));
        this.flowerPotData = tag.getInteger("Data");
        if (mcc$level != null) mcc$plant();
    }

    /** Puts a plant (item and metadata; null for none) into the pot. */
    public void func_145964_a(Item item, int data) {
        this.flowerPotItem = item;
        this.flowerPotData = data;
        if (mcc$level != null) mcc$plant();
    }

    @Override
    public void mcc$from(net.minecraft.world.level.block.state.BlockState state) {
        if (!(state.getBlock() instanceof net.minecraft.world.level.block.FlowerPotBlock pot)) return; // a mod's own pot says it itself
        flowerPotItem = null;
        flowerPotData = 0;
        if (pot.getPotted() == net.minecraft.world.level.block.Blocks.AIR) return;
        var plant = pot.getPotted().defaultBlockState();
        var block = org.kylebeep.legacyconnector.v1_7_10.bridge.BlockBridge.legacyBlock(plant);
        flowerPotItem = block == null ? null : Item.getItemFromBlock(block);
        flowerPotData = org.kylebeep.legacyconnector.v1_7_10.bridge.BlockBridge.legacyMeta(plant);
    }

    @Override
    public net.minecraft.world.level.block.state.BlockState mcc$told(net.minecraft.world.level.block.state.BlockState now) {
        var legacyBlock = flowerPotItem == null ? null : legacyconnector.v1_7_10.net.minecraft.block.Block.getBlockFromItem(flowerPotItem);
        var plant = legacyBlock == null ? null : org.kylebeep.legacyconnector.v1_7_10.bridge.BlockBridge.toModern(legacyBlock, flowerPotData);
        return org.kylebeep.legacyconnector.core.flatten.ToldByTile.pot(now, plant == null ? null : plant.getBlock());
    }

    /** Replaces the modern pot by the pot holding the plant's block (the empty pot when the plant cannot be potted). */
    private void mcc$plant() {
        if (!(mcc$level.getBlockState(mcc$pos).getBlock() instanceof net.minecraft.world.level.block.FlowerPotBlock current)) return;
        var then = mcc$told(current.defaultBlockState());
        if (then.getBlock() != current) mcc$level.setBlock(mcc$pos, then, 3);
    }

    public Item getFlowerPotItem() {
        return flowerPotItem;
    }

    public int getFlowerPotData() {
        return flowerPotData;
    }

    /** The clients are told what it holds. */
    @Override
    public legacyconnector.v1_7_10.net.minecraft.network.Packet getDescriptionPacket() {
        return mcc$savedAs(5);
    }

    @Override
    public boolean mcc$loadsPacket(int type) {
        return type == 5;
    }
}
