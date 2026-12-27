package legacyconnector.v1_12_2.net.minecraft.item;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.client.util.ITooltipFlag;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 item of air: named and described by its block. */
public class ItemAir extends Item {
    private final Block block;

    public ItemAir(Block blockIn) {
        this.block = blockIn;
    }

    @Override
    public String getUnlocalizedName() {
        return block.getUnlocalizedName();
    }

    @Override
    protected String defaultKey(ItemStack stack) {
        return block.getUnlocalizedName();
    }

    @Override
    public void addInformation(ItemStack stack, World worldIn, java.util.List<String> tooltip, ITooltipFlag flagIn) {
        super.addInformation(stack, worldIn, tooltip, flagIn);
        block.addInformation(stack, worldIn, tooltip, flagIn);
    }
}
