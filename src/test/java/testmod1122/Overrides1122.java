package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.util.DamageSource;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraftforge.common.ISpecialArmor;

/** A mod's overrides of methods that only the game called. */
public final class Overrides1122 {
    private Overrides1122() {}

    /** A detector that hears its neighbours change. */
    public static class Watcher extends Block {
        public final java.util.List<String> heard = new java.util.ArrayList<>();

        public Watcher() {
            super(Material.ROCK);
        }

        @Override
        public void observedNeighborChange(IBlockState state, World world, BlockPos pos, Block changed, BlockPos from) {
            heard.add(pos.getX() + " " + pos.getY() + " " + pos.getZ() + " from " + from.getX() + " " + from.getY() + " " + from.getZ());
        }
    }

    /** An energy suit's piece: seven points for the chest (slot 2), counted from the boots. */
    public static class Suit extends Item implements ISpecialArmor {
        @Override
        public ArmorProperties getProperties(EntityLivingBase player, ItemStack armor, DamageSource source, double damage, int slot) {
            return new ArmorProperties(0, 0, 0);
        }

        @Override
        public int getArmorDisplay(EntityPlayer player, ItemStack armor, int slot) {
            return slot == 2 ? 7 : 100;
        }

        @Override
        public void damageArmor(EntityLivingBase entity, ItemStack stack, DamageSource source, int damage, int slot) {}
    }

    /** A thing that says nothing about its border. */
    public static class Quiet extends Entity {
        public Quiet(World world) {
            super(world);
        }

        @Override
        public void entityInit() {}

        @Override
        public void readEntityFromNBT(NBTTagCompound tag) {}

        @Override
        public void writeEntityToNBT(NBTTagCompound tag) {}
    }

    /** One that is easy to point at. */
    public static class Wide extends Quiet {
        public Wide(World world) {
            super(world);
        }

        @Override
        public float getCollisionBorderSize() {
            return 1.5F;
        }
    }
}
