package legacyconnector.v1_12_2.net.minecraft.item;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.advancements.CriteriaTriggers;
import legacyconnector.v1_12_2.net.minecraft.block.BlockEndPortalFrame;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.block.state.pattern.BlockPattern;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityEnderEye;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.init.SoundEvents;
import legacyconnector.v1_12_2.net.minecraft.stats.StatList;
import legacyconnector.v1_12_2.net.minecraft.util.ActionResult;
import legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.util.EnumParticleTypes;
import legacyconnector.v1_12_2.net.minecraft.util.SoundCategory;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.RayTraceResult;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.WorldServer;

/** 1.12.2 eye of ender: fills a portal frame (the twelfth opens the portal), else flies towards the nearest stronghold. */
public class ItemEnderEye extends Item {
    public ItemEnderEye() {
        setCreativeTab(CreativeTabs.MISC);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World worldIn, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (mcc$vanillaModern != null) return super.onItemUse(player, worldIn, pos, hand, facing, hitX, hitY, hitZ); // the game's own item
        IBlockState state = worldIn.getBlockState(pos);
        ItemStack itemstack = player.getHeldItem(hand);
        if (!player.canPlayerEdit(pos.offset(facing), facing, itemstack) || state.getBlock() != Blocks.END_PORTAL_FRAME
                || state.getValue(BlockEndPortalFrame.EYE)) return EnumActionResult.FAIL;
        if (worldIn.isRemote) return EnumActionResult.SUCCESS;
        worldIn.setBlockState(pos, state.withProperty(BlockEndPortalFrame.EYE, true), 2);
        worldIn.updateComparatorOutputLevel(pos, Blocks.END_PORTAL_FRAME);
        itemstack.shrink(1);
        for (int i = 0; i < 16; ++i) {
            worldIn.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, (double) ((float) pos.getX() + (5.0F + itemRand.nextFloat() * 6.0F) / 16.0F), (double) ((float) pos.getY() + 0.8125F),
                    (double) ((float) pos.getZ() + (5.0F + itemRand.nextFloat() * 6.0F) / 16.0F), 0.0D, 0.0D, 0.0D);
        }
        worldIn.playSound(null, pos, SoundEvents.BLOCK_END_PORTAL_FRAME_FILL, SoundCategory.BLOCKS, 1.0F, 1.0F);
        BlockPattern.PatternHelper frame = BlockEndPortalFrame.getOrCreatePortalShape().match(worldIn, pos);
        if (frame != null) {
            BlockPos corner = frame.getFrontTopLeft().add(-3, 0, -3);
            for (int i = 0; i < 3; ++i) for (int j = 0; j < 3; ++j) worldIn.setBlockState(corner.add(i, 0, j), Blocks.END_PORTAL.getDefaultState(), 2);
            worldIn.playBroadcastSound(1038, corner.add(1, 0, 1), 0);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World worldIn, EntityPlayer playerIn, EnumHand handIn) {
        ItemStack itemstack = playerIn.getHeldItem(handIn);
        RayTraceResult hit = rayTrace(worldIn, playerIn, false);
        if (hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK && worldIn.getBlockState(hit.getBlockPos()).getBlock() == Blocks.END_PORTAL_FRAME) {
            return new ActionResult<>(EnumActionResult.PASS, itemstack);
        }
        playerIn.setActiveHand(handIn);
        BlockPos stronghold = worldIn.isRemote || !(worldIn instanceof WorldServer server) ? null
                : server.getChunkProvider().getNearestStructurePos(worldIn, "Stronghold", new BlockPos(playerIn), false);
        if (stronghold == null) return new ActionResult<>(EnumActionResult.SUCCESS, itemstack);
        EntityEnderEye eye = new EntityEnderEye(worldIn, Entity.mcc$get$posX(playerIn), Entity.mcc$get$posY(playerIn) + (double) (Entity.mcc$get$height(playerIn) / 2.0F), Entity.mcc$get$posZ(playerIn));
        eye.moveTowards(stronghold);
        worldIn.spawnEntity(eye);
        if (playerIn instanceof EntityPlayerMP mp) CriteriaTriggers.USED_ENDER_EYE.trigger(mp, stronghold);
        worldIn.playSound(null, Entity.mcc$get$posX(playerIn), Entity.mcc$get$posY(playerIn), Entity.mcc$get$posZ(playerIn), SoundEvents.ENTITY_ENDEREYE_LAUNCH, SoundCategory.NEUTRAL, 0.5F,
                0.4F / (itemRand.nextFloat() * 0.4F + 0.8F));
        worldIn.playEvent(null, 1003, new BlockPos(playerIn), 0);
        if (!playerIn.isCreative()) itemstack.shrink(1);
        playerIn.addStat(StatList.getObjectUseStats(this));
        return new ActionResult<>(EnumActionResult.SUCCESS, itemstack);
    }
}
