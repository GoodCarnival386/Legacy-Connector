package legacyconnector.v1_12_2.net.minecraft.item;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.advancements.CriteriaTriggers;
import legacyconnector.v1_12_2.net.minecraft.block.BlockStandingSign;
import legacyconnector.v1_12_2.net.minecraft.block.BlockWallSign;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntitySign;
import legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 sign item: stands on a block, turned to the player, or hangs on its side, and opens to be written. */
public class ItemSign extends Item {
    public ItemSign() {
        this.maxStackSize = 16;
        setCreativeTab(CreativeTabs.DECORATIONS);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World worldIn, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (mcc$vanillaModern != null) return super.onItemUse(player, worldIn, pos, hand, facing, hitX, hitY, hitZ); // the game's own item
        IBlockState state = worldIn.getBlockState(pos);
        boolean replaceable = state.getBlock().isReplaceable(worldIn, pos);
        if (facing == EnumFacing.DOWN || !state.getMaterial().isSolid() && !replaceable || replaceable && facing != EnumFacing.UP) return EnumActionResult.FAIL;
        pos = pos.offset(facing);
        ItemStack itemstack = player.getHeldItem(hand);
        if (!player.canPlayerEdit(pos, facing, itemstack) || !Blocks.STANDING_SIGN.canPlaceBlockAt(worldIn, pos)) return EnumActionResult.FAIL;
        if (worldIn.isRemote) return EnumActionResult.SUCCESS;
        if (replaceable) pos = pos.down();
        if (facing == EnumFacing.UP) {
            int turn = MathHelper.floor((double) ((Entity.mcc$get$rotationYaw(player) + 180.0F) * 16.0F / 360.0F) + 0.5D) & 15;
            worldIn.setBlockState(pos, Blocks.STANDING_SIGN.getDefaultState().withProperty(BlockStandingSign.ROTATION, turn), 11);
        } else {
            worldIn.setBlockState(pos, Blocks.WALL_SIGN.getDefaultState().withProperty(BlockWallSign.FACING, facing), 11);
        }
        if (worldIn.getTileEntity(pos) instanceof TileEntitySign sign && !ItemBlock.setTileEntityNBT(worldIn, player, pos, itemstack)) player.openEditSign(sign);
        if (player instanceof EntityPlayerMP mp) CriteriaTriggers.PLACED_BLOCK.trigger(mp, pos, itemstack);
        itemstack.shrink(1);
        return EnumActionResult.SUCCESS;
    }
}
