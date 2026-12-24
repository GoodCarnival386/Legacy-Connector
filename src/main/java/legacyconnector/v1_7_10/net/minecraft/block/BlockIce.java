package legacyconnector.v1_7_10.net.minecraft.block;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.EnumSkyBlock;
import legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;

/** Ice: slippery and melts to water. */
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

    @Override
    public int getRenderBlockPass() {
        return 1;
    }

    @Override
    public boolean shouldSideBeRendered(IBlockAccess world, int x, int y, int z, int side) {
        return super.shouldSideBeRendered(world, x, y, z, 1 - side);
    }

    /** Broken without Silk Touch it leaves water when something is below it (nothing where water boils away). */
    @Override
    public void harvestBlock(World world, EntityPlayer player, int x, int y, int z, int meta) {
        mcc$countHarvest(player);
        if (mcc$harvestSilk(world, player, x, y, z, meta)) return;
        if (World.mcc$get$provider(world).isHellWorld) {
            world.setBlockToAir(x, y, z);
            return;
        }
        mcc$harvestDrops(world, player, x, y, z, meta);
        Material below = world.getBlock(x, y - 1, z).getMaterial();
        if (below.blocksMovement() || below.isLiquid()) world.setBlock(x, y, z, Blocks.flowing_water);
    }

    @Override
    public int quantityDropped(Random random) {
        return 0;
    }

    /** Melts beside a bright lamp. */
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
        return 0;
    }
}
