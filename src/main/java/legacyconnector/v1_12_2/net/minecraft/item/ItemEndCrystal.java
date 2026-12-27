package legacyconnector.v1_12_2.net.minecraft.item;

import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityEnderCrystal;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.WorldProviderEnd;

/** 1.12.2 end crystal: stands on obsidian and bedrock where nothing is in the way; four of them call the dragon back. */
public class ItemEndCrystal extends Item {
    public ItemEndCrystal() {
        setTranslationKey("end_crystal");
        setCreativeTab(CreativeTabs.DECORATIONS);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World worldIn, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (mcc$vanillaModern != null) return super.onItemUse(player, worldIn, pos, hand, facing, hitX, hitY, hitZ); // the game's own item
        IBlockState state = worldIn.getBlockState(pos);
        if (state.getBlock() != Blocks.OBSIDIAN && state.getBlock() != Blocks.BEDROCK) return EnumActionResult.FAIL;
        BlockPos above = pos.up();
        ItemStack itemstack = player.getHeldItem(hand);
        if (!player.canPlayerEdit(above, facing, itemstack)) return EnumActionResult.FAIL;
        BlockPos second = above.up();
        if (!worldIn.isAirBlock(above) && !worldIn.getBlockState(above).getBlock().isReplaceable(worldIn, above)
                || !worldIn.isAirBlock(second) && !worldIn.getBlockState(second).getBlock().isReplaceable(worldIn, second)) return EnumActionResult.FAIL;
        double x = above.getX(), y = above.getY(), z = above.getZ();
        if (!worldIn.getEntitiesWithinAABBExcludingEntity(null, new AxisAlignedBB(x, y, z, x + 1.0D, y + 2.0D, z + 1.0D)).isEmpty()) return EnumActionResult.FAIL;
        if (!worldIn.isRemote) {
            EntityEnderCrystal crystal = new EntityEnderCrystal(worldIn, pos.getX() + 0.5F, pos.getY() + 1, pos.getZ() + 0.5F);
            crystal.setShowBottom(false);
            worldIn.spawnEntity(crystal);
            if (World.mcc$get$provider(worldIn) instanceof WorldProviderEnd end && end.getDragonFightManager() != null) end.getDragonFightManager().respawnDragon();
        }
        itemstack.shrink(1);
        return EnumActionResult.SUCCESS;
    }

    @Override
    public boolean hasEffect(ItemStack stack) {
        return true;
    }
}
