package legacyconnector.v1_12_2.net.minecraft.item;

import legacyconnector.v1_12_2.net.minecraft.block.Block;

/** The item of a shulker box: one per stack. */
public class ItemShulkerBox extends ItemBlock {
    public ItemShulkerBox(Block blockInstance) {
        super(blockInstance);
        setMaxStackSize(1);
    }
}
