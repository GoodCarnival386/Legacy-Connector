package legacyconnector.v1_12_2.net.minecraft.block;

import legacyconnector.v1_12_2.net.minecraft.block.material.MapColor;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 magma block: lit (light 0.2), burns what walks on it unless it sneaks or resists fire. */
public class BlockMagma extends Block {
    public BlockMagma() {
        super(Material.ROCK);
        setCreativeTab(CreativeTabs.BUILDING_BLOCKS);
        setLightLevel(0.2F);
        setTickRandomly(true);
    }

    @Override
    public void onEntityWalk(World worldIn, BlockPos pos, Entity entityIn) {
        if (!entityIn.isImmuneToFire() && entityIn instanceof EntityLivingBase living
                && !legacyconnector.v1_12_2.net.minecraft.enchantment.EnchantmentHelper.hasFrostWalkerEnchantment(living)) {
            entityIn.attackEntityFrom(legacyconnector.v1_12_2.net.minecraft.util.DamageSource.HOT_FLOOR, 1.0F);
        }
        super.onEntityWalk(worldIn, pos, entityIn);
    }

    @Override
    public boolean canEntitySpawn(IBlockState state, Entity entityIn) {
        return entityIn.isImmuneToFire();
    }

    @Override
    public MapColor getMapColor(legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState state, legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess worldIn, BlockPos pos) {
        return MapColor.NETHERRACK;
    }

    /** Drawn in full light. */
    @Override
    public int getPackedLightmapCoords(legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState state, legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess source, BlockPos pos) {
        return 15728880;
    }

    /** It boils away the water above it. */
    @Override
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, java.util.Random rand) {
        BlockPos above = pos.up();
        Block there = worldIn.getBlockState(above).getBlock();
        if (there != legacyconnector.v1_12_2.net.minecraft.init.Blocks.WATER && there != legacyconnector.v1_12_2.net.minecraft.init.Blocks.FLOWING_WATER) return;
        worldIn.setBlockToAir(above);
        worldIn.playSound((legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer) null, pos, legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.BLOCK_FIRE_EXTINGUISH,
                legacyconnector.v1_12_2.net.minecraft.util.SoundCategory.BLOCKS, 0.5F, 2.6F + (worldIn.rand.nextFloat() - worldIn.rand.nextFloat()) * 0.8F);
        if (worldIn instanceof legacyconnector.v1_12_2.net.minecraft.world.WorldServer server) {
            server.spawnParticle(legacyconnector.v1_12_2.net.minecraft.util.EnumParticleTypes.SMOKE_LARGE, above.getX() + 0.5D, above.getY() + 0.25D, above.getZ() + 0.5D, 8, 0.5D, 0.25D, 0.5D, 0.0D);
        }
    }
}
