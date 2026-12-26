package legacyconnector.v1_12_2.net.minecraft.item;

import legacyconnector.v1_12_2.net.minecraft.advancements.CriteriaTriggers;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.SoundType;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.util.SoundCategory;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** An item that places a block without being its block item (sugar cane, cake, repeaters...). */
public class ItemBlockSpecial extends Item {
    private final Block block;

    public ItemBlockSpecial(Block block) {
        this.block = block;
    }

    public Block getBlock() {
        return block;
    }

    /** The metadata the block is placed with: 0 (an {@code ItemBlock} gives the stack's). */
    protected int mcc$placedMeta(ItemStack stack) {
        return 0;
    }

    /** Placement as 1.12.2 did it: the world must let the block stand there (no entity in its box), and the block's place sound is played. */
    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World worldIn, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!worldIn.getBlockState(pos).getBlock().isReplaceable(worldIn, pos)) pos = pos.offset(facing);
        ItemStack itemstack = player.getHeldItem(hand);
        if (itemstack.isEmpty() || !player.canPlayerEdit(pos, facing, itemstack) || !worldIn.mayPlace(block, pos, false, facing, player)) return EnumActionResult.FAIL;
        IBlockState placed = block.getStateForPlacement(worldIn, pos, facing, hitX, hitY, hitZ, mcc$placedMeta(itemstack), player, hand);
        if (!worldIn.setBlockState(pos, placed, 11)) return EnumActionResult.FAIL;
        IBlockState now = worldIn.getBlockState(pos);
        if (now.getBlock() == block) {
            ItemBlock.setTileEntityNBT(worldIn, player, pos, itemstack);
            now.getBlock().onBlockPlacedBy(worldIn, pos, now, player, itemstack);
            if (player instanceof EntityPlayerMP placer) CriteriaTriggers.PLACED_BLOCK.trigger(placer, pos, itemstack);
        }
        SoundType sound = now.getBlock().getSoundType(now, worldIn, pos, player);
        worldIn.playSound(player, pos, sound.getPlaceSound(), SoundCategory.BLOCKS, (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
        itemstack.shrink(1);
        return EnumActionResult.SUCCESS;
    }
}
