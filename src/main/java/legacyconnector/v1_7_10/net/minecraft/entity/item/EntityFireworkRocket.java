package legacyconnector.v1_7_10.net.minecraft.entity.item;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import org.kylepitcock.legacyconnector.core.itemdata.PlainItemData;

/** A firework rocket in flight. Constructing this exact class makes a modern rocket, which flies and explodes; a mod's subclass rises and disappears. */
public class EntityFireworkRocket extends Entity {
    private int fireworkAge;
    private int lifetime;

    public EntityFireworkRocket(World world) {
        super(world);
        setSize(0.25F, 0.25F);
    }

    /** Flies for {@code Flight} of the stack's {@code Fireworks} tag, whatever item it is, and explodes as the tag says. */
    public EntityFireworkRocket(World world, double x, double y, double z, ItemStack stack) {
        this(world);
        setPosition(x, y, z);
        var tag = stack == null ? null : stack.getTagCompound();
        var rocket = PlainItemData.rocketOf(tag == null ? null : tag.mcc$modern());
        this.lifetime = 10 * (1 + rocket.get(DataComponents.FIREWORKS).flightDuration()) + rand.nextInt(6) + rand.nextInt(7);
        setVelocity(rand.nextGaussian() * 0.001D, 0.05D, rand.nextGaussian() * 0.001D);
        var m = mcc$rocket();
        if (m == null) return;
        var data = new net.minecraft.nbt.CompoundTag();
        m.saveWithoutId(data);
        data.put("FireworksItem", rocket.save(m.registryAccess()));
        data.putInt("LifeTime", lifetime);
        m.load(data);
    }

    private FireworkRocketEntity mcc$rocket() {
        return mcc$entity instanceof FireworkRocketEntity m && !mcc$hosted() ? m : null;
    }

    @Override
    protected void entityInit() {
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (mcc$rocket() != null) return;
        setVelocity(mcc$get$motionX(this) * 1.15D, mcc$get$motionY(this) + 0.04D, mcc$get$motionZ(this) * 1.15D);
        setPosition(mcc$get$posX(this) + mcc$get$motionX(this), mcc$get$posY(this) + mcc$get$motionY(this), mcc$get$posZ(this) + mcc$get$motionZ(this));
        if (++fireworkAge > lifetime && !mcc$world().isRemote) setDead();
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        fireworkAge = tag.getInteger("Life");
        lifetime = tag.getInteger("LifeTime");
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        tag.setInteger("Life", fireworkAge);
        tag.setInteger("LifeTime", lifetime);
    }
}
