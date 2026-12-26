package legacyconnector.v1_7_10.net.minecraft.tileentity;

import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;

/** The tile entity of an ender chest: who looks into it, its lid and its sounds; the contents belong to the player. */
public class TileEntityEnderChest extends TileEntity {
    /** The lid, 0 shut to 1 open. */
    public float field_145972_a;
    public float prevLidAngle;
    /** Players looking into it. */
    public int field_145973_j;
    private int field_145974_k;

    @Override
    public void updateEntity() {
        super.updateEntity();
        if (worldObj == null) return;
        if (++field_145974_k % 20 * 4 == 0) mcc$tell();
        prevLidAngle = field_145972_a;
        if (field_145973_j > 0 && field_145972_a == 0.0F) mcc$play("random.chestopen");
        if (field_145973_j == 0 && field_145972_a > 0.0F || field_145973_j > 0 && field_145972_a < 1.0F) {
            field_145972_a = Math.min(1.0F, field_145973_j > 0 ? field_145972_a + 0.1F : field_145972_a - 0.1F);
            if (field_145972_a < 0.5F && prevLidAngle >= 0.5F) mcc$play("random.chestclosed");
            if (field_145972_a < 0.0F) field_145972_a = 0.0F;
        }
    }

    private void mcc$play(String sound) {
        worldObj.playSoundEffect(xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D, sound, 0.5F, worldObj.rand.nextFloat() * 0.1F + 0.9F);
    }

    /** 1.7.10 named the game's ender chest here, whatever block the tile entity stands in. */
    private void mcc$tell() {
        if (worldObj != null) worldObj.addBlockEvent(xCoord, yCoord, zCoord, Blocks.ender_chest, 1, field_145973_j);
    }

    @Override
    public boolean receiveClientEvent(int id, int type) {
        if (id != 1) return super.receiveClientEvent(id, type);
        field_145973_j = type;
        return true;
    }

    @Override
    public void invalidate() {
        updateContainingBlockInfo();
        super.invalidate();
    }

    /** A player opens it. */
    public void func_145969_a() {
        ++field_145973_j;
        mcc$tell();
    }

    /** A player closes it. */
    public void func_145970_b() {
        --field_145973_j;
        mcc$tell();
    }

    /** Whether the player may keep looking into it: it still stands there, within 8 blocks. */
    public boolean func_145971_a(EntityPlayer player) {
        if (worldObj == null) return false;
        TileEntity there = worldObj.getTileEntity(xCoord, yCoord, zCoord);
        boolean stands = there == this || there != null && mcc$host != null && there.mcc$host == mcc$host; // another view of the same chest
        return stands && player.getDistanceSq(xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D) <= 64.0D;
    }
}
