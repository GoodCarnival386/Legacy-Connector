package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A crate whose item keeps what is in it, and a world of one crate. */
public class Crate1122 extends TileEntity {
    public int apples;
    public String owner = "nobody";
    public int saves;

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        apples = compound.getInteger("Apples");
        owner = compound.getString("Owner");
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        compound.setInteger("Apples", apples);
        compound.setString("Owner", owner);
        return super.writeToNBT(compound);
    }

    @Override
    public void markDirty() {
        saves++;
    }

    /** One only operators may fill. */
    public static class Locked extends Crate1122 {
        @Override
        public boolean onlyOpsCanSetNbt() {
            return true;
        }
    }

    /** Made without its constructor. */
    public static class Place extends World {
        public TileEntity crate;

        private Place() {
            super((net.minecraft.world.level.Level) null);
        }

        @Override
        public TileEntity getTileEntity(BlockPos pos) {
            return crate;
        }
    }
}
