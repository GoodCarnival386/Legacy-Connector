package legacyconnector.v1_12_2.net.minecraft.item;

import legacyconnector.v1_12_2.net.minecraft.advancements.CriteriaTriggers;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 redstone dust: places the wire. */
public class ItemRedstone extends Item {
    public ItemRedstone() {
        setCreativeTab(CreativeTabs.REDSTONE);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World worldIn, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (mcc$vanillaModern != null) return super.onItemUse(player, worldIn, pos, hand, facing, hitX, hitY, hitZ); // the game's own item
        BlockPos target = worldIn.getBlockState(pos).getBlock().isReplaceable(worldIn, pos) ? pos : pos.offset(facing);
        ItemStack itemstack = player.getHeldItem(hand);
        if (!player.canPlayerEdit(target, facing, itemstack) || !worldIn.mayPlace(worldIn.getBlockState(target).getBlock(), target, false, facing, player)
                || !Blocks.REDSTONE_WIRE.canPlaceBlockAt(worldIn, target)) return EnumActionResult.FAIL;
        worldIn.setBlockState(target, Blocks.REDSTONE_WIRE.getDefaultState());
        if (player instanceof EntityPlayerMP mp) CriteriaTriggers.PLACED_BLOCK.trigger(mp, target, itemstack);
        itemstack.shrink(1);
        return EnumActionResult.SUCCESS;
    }
}
