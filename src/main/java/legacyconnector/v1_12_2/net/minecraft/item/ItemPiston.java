package legacyconnector.v1_12_2.net.minecraft.item;

import legacyconnector.v1_12_2.net.minecraft.block.Block;

/** The item of a piston: whatever its damage, it places the metadata 7. */
public class ItemPiston extends ItemBlock {
    public ItemPiston(Block block) {
        super(block);
    }

    @Override
    public int getMetadata(int damage) {
        return 7;
    }
}
