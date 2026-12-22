package legacyconnector.v1_7_10.net.minecraft.entity.item;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A firework rocket in flight: it carries its item in the data watcher (8), rises, and tells the clients (state 17) to draw the explosion. */
public class EntityFireworkRocket extends Entity {
    private int fireworkAge;
    private int lifetime;

    public EntityFireworkRocket(World world) {
        super(world);
        setSize(0.25F, 0.25F);
    }

    public EntityFireworkRocket(World world, double x, double y, double z, ItemStack stack) {
        this(world);
        setPosition(x, y, z);
        int flight = 1;
        if (stack != null && stack.hasTagCompound()) {
            dataWatcher.updateObject(8, stack);
            NBTTagCompound fireworks = stack.getTagCompound().getCompoundTag("Fireworks");
            if (fireworks != null) flight += fireworks.getByte("Flight");
        }
        setVelocity(rand.nextGaussian() * 0.001D, 0.05D, rand.nextGaussian() * 0.001D);
        this.lifetime = 10 * flight + rand.nextInt(6) + rand.nextInt(7);
    }

    @Override
    protected void entityInit() {
        dataWatcher.addObjectByDataType(8, 5);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        setVelocity(mcc$get$motionX(this) * 1.15D, mcc$get$motionY(this) + 0.04D, mcc$get$motionZ(this) * 1.15D);
        moveEntity(mcc$get$motionX(this), mcc$get$motionY(this), mcc$get$motionZ(this));
        World world = mcc$world();
        if (fireworkAge == 0) world.playSoundAtEntity(this, "fireworks.launch", 3.0F, 1.0F);
        fireworkAge++;
        if (world.isRemote) {
            world.spawnParticle("fireworksSpark", mcc$get$posX(this), mcc$get$posY(this) - 0.3D, mcc$get$posZ(this),
                    rand.nextGaussian() * 0.05D, -mcc$get$motionY(this) * 0.5D, rand.nextGaussian() * 0.05D);
        }
        if (!world.isRemote && fireworkAge > lifetime) {
            world.setEntityState(this, (byte) 17);
            setDead();
        }
    }

    @Override
    public void handleHealthUpdate(byte state) {
        World world = mcc$world();
        if (state == 17 && world.isRemote) {
            ItemStack stack = dataWatcher.getWatchableObjectItemStack(8);
            NBTTagCompound fireworks = stack != null && stack.hasTagCompound() ? stack.getTagCompound().getCompoundTag("Fireworks") : null;
            world.makeFireworks(mcc$get$posX(this), mcc$get$posY(this), mcc$get$posZ(this), mcc$get$motionX(this), mcc$get$motionY(this), mcc$get$motionZ(this), fireworks);
        }
        super.handleHealthUpdate(state);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        fireworkAge = tag.getInteger("Life");
        lifetime = tag.getInteger("LifeTime");
        NBTTagCompound item = tag.getCompoundTag("FireworksItem");
        if (item != null) {
            ItemStack stack = ItemStack.loadItemStackFromNBT(item);
            if (stack != null) dataWatcher.updateObject(8, stack);
        }
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        tag.setInteger("Life", fireworkAge);
        tag.setInteger("LifeTime", lifetime);
        ItemStack stack = dataWatcher.getWatchableObjectItemStack(8);
        if (stack != null) {
            NBTTagCompound item = new NBTTagCompound();
            stack.writeToNBT(item);
            tag.setTag("FireworksItem", item);
        }
    }
}
