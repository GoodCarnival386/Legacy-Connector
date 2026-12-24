package legacyconnector.v1_12_2.net.minecraft.entity.item;

import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 hopper minecart (5 slots). */
public class EntityMinecartHopper extends EntityMinecartContainer implements legacyconnector.v1_12_2.net.minecraft.tileentity.IHopper {
    /** Whether it moves items; the name is the original's. */
    private boolean isBlocked = true;

    public EntityMinecartHopper(World world) {
        super(world);
    }

    public EntityMinecartHopper(World world, double x, double y, double z) {
        super(world, x, y, z);
    }

    protected EntityMinecartHopper(net.minecraft.world.entity.Entity modern) {
        super(modern);
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState getDefaultDisplayTile() {
        return legacyconnector.v1_12_2.net.minecraft.init.Blocks.HOPPER.getDefaultState();
    }

    @Override
    public int getDefaultDisplayTileOffset() {
        return 1;
    }

    @Override
    public Type getType() {
        return Type.HOPPER;
    }

    @Override
    public int getSizeInventory() {
        return 5;
    }

    private net.minecraft.world.entity.vehicle.MinecartHopper mcc$hopper() {
        return !mcc$hosted() && mcc$entity instanceof net.minecraft.world.entity.vehicle.MinecartHopper h ? h : null;
    }

    /** Whether it moves items: true unless a powered activator rail stopped it. */
    public boolean getBlocked() {
        var h = mcc$hopper();
        return h != null ? h.isEnabled() : isBlocked;
    }

    public void setBlocked(boolean enabled) {
        var h = mcc$hopper();
        if (h != null) h.setEnabled(enabled);
        else isBlocked = enabled;
    }

    @Override
    public World getWorld() {
        return mcc$get$world(this);
    }

    @Override
    public double getXPos() {
        return mcc$get$posX(this);
    }

    @Override
    public double getYPos() {
        return mcc$get$posY(this) + 0.5D;
    }

    @Override
    public double getZPos() {
        return mcc$get$posZ(this);
    }

    @Override
    public String getGuiID() {
        return "minecraft:hopper";
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.inventory.Container createContainer(legacyconnector.v1_12_2.net.minecraft.entity.player.InventoryPlayer playerInventory,
            legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer playerIn) {
        return new legacyconnector.v1_12_2.net.minecraft.inventory.ContainerHopper(playerInventory, this, playerIn);
    }
}
