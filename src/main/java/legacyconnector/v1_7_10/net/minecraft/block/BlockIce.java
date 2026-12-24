package legacyconnector.v1_7_10.net.minecraft.block;

import java.util.ArrayList;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_7_10.net.minecraft.enchantment.EnchantmentHelper;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.stats.StatBase;
import legacyconnector.v1_7_10.net.minecraft.stats.StatList;
import legacyconnector.v1_7_10.net.minecraft.world.EnumSkyBlock;
import legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** Ice: slippery, melts to water beside a light and when mined, drops itself to silk touch only. Vanilla ice itself is the modern block. */
public class BlockIce extends BlockBreakable {
    public BlockIce(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    public BlockIce() {
        super("ice", Material.ice, false);
        this.slipperiness = 0.98F;
        setTickRandomly(true);
        setCreativeTab(CreativeTabs.tabBlock);
    }

    /** 1.7.10 asked for the opposite face here. */
    @Override
    public boolean shouldSideBeRendered(IBlockAccess world, int x, int y, int z, int side) {
        return super.shouldSideBeRendered(world, x, y, z, mcc$vanilla != null ? side : 1 - side);
    }

    @Override
    public void harvestBlock(World world, EntityPlayer player, int x, int y, int z, int meta) {
        if (mcc$vanilla != null) {
            super.harvestBlock(world, player, x, y, z, meta);
            return;
        }
        int id = getIdFromBlock(this);
        StatBase mined = id >= 0 && id < StatList.mineBlockStatArray.length ? StatList.mineBlockStatArray[id] : null; // ids go past 4095 here
        if (mined != null) player.addStat(mined, 1);
        player.addExhaustion(0.025F);
        if (canSilkHarvest(world, player, x, y, z, meta) && EnchantmentHelper.getSilkTouchModifier(player)) {
            ArrayList<ItemStack> drops = new ArrayList<>();
            ItemStack whole = createStackedBlock(meta);
            if (whole != null) drops.add(whole);
            legacyconnector.v1_7_10.net.minecraftforge.event.ForgeEventFactory.fireBlockHarvesting(drops, world, this, x, y, z, meta, 0, 1.0F, true, player);
            for (ItemStack drop : drops) dropBlockAsItem(world, x, y, z, drop);
            return;
        }
        if (World.mcc$get$provider(world).isHellWorld) {
            world.setBlockToAir(x, y, z);
            return;
        }
        int fortune = EnchantmentHelper.getFortuneModifier(player);
        harvesters.set(player);
        dropBlockAsItem(world, x, y, z, meta, fortune);
        harvesters.set(null);
        Material below = world.getBlock(x, y - 1, z).getMaterial();
        if (below.blocksMovement() || below.isLiquid()) world.setBlock(x, y, z, Blocks.flowing_water);
    }

    @Override
    public int quantityDropped(Random random) {
        return mcc$vanilla != null ? super.quantityDropped(random) : 0;
    }

    /** Melts where the block light is above 11 less its own opacity. */
    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        if (mcc$vanilla != null) {
            super.updateTick(world, x, y, z, random);
            return;
        }
        if (world.getSavedLightValue(EnumSkyBlock.Block, x, y, z) <= 11 - getLightOpacity()) return;
        if (World.mcc$get$provider(world).isHellWorld) {
            world.setBlockToAir(x, y, z);
            return;
        }
        dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z), 0);
        world.setBlock(x, y, z, Blocks.water);
    }

    @Override
    public int getMobilityFlag() {
        return mcc$vanilla != null ? super.getMobilityFlag() : 0;
    }
}
