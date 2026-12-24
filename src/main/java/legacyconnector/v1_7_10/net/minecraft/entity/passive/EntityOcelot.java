package legacyconnector.v1_7_10.net.minecraft.entity.passive;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityAgeable;
import net.minecraft.world.entity.LivingEntity;

/**
 * Legacy ocelot; in 1.7.10 a tamed ocelot was the cat. Modern cats and ocelots are presented as this class (views keep their
 * modern AI): Witchery's Rite of Binding finds the player's tamed cat as an {@code EntityOcelot} and turns it into its familiar.
 */
public class EntityOcelot extends EntityTameable {

    public EntityOcelot(legacyconnector.v1_7_10.net.minecraft.world.World world) {
        super(world);
        // The vanilla task list, in vanilla order: mod subclasses remove and replace entries by index.
        tasks.addTask(1, new legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAISwimming(this));
        tasks.addTask(2, new legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAISit(this));
        tasks.addTask(3, new legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAITempt(this, 0.6, legacyconnector.v1_7_10.net.minecraft.init.Items.fish, true));
        tasks.addTask(4, new legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAIAvoidEntity(this,
                legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer.class, 16.0F, 0.8, 1.33));
        tasks.addTask(5, new legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAIFollowOwner(this, 1.0, 10.0F, 5.0F));
        tasks.addTask(6, new legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAIOcelotSit(this, 1.33));
        tasks.addTask(7, new legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAILeapAtTarget(this, 0.3F));
        tasks.addTask(8, new legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAIOcelotAttack(this));
        tasks.addTask(9, new legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAIMate(this, 0.8));
        tasks.addTask(10, new legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAIWander(this, 0.8));
        tasks.addTask(11, new legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAIWatchClosest(this,
                legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer.class, 10.0F));
        // Vanilla hunted chickens while untamed; the chicken class is not part of the shim, so nothing matches.
        targetTasks.addTask(1, new legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAITargetNonTamed(this, Void.class, 750, false));
    }

    /** Two times in three, on grass or leaves from the sea level up, whatever the light. */
    @Override
    public boolean getCanSpawnHere() {
        if (rand.nextInt(3) == 0) return false;
        if (mcc$entity == null) return true;
        if (!mcc$freeSpot()) return false;
        int x = net.minecraft.util.Mth.floor(mcc$x()), y = net.minecraft.util.Mth.floor(mcc$entity.getBoundingBox().minY), z = net.minecraft.util.Mth.floor(mcc$z());
        if (y < 63) return false;
        var level = mcc$worldOverride != null ? mcc$worldOverride : mcc$entity.level();
        if (mcc$worldOverride != null && !org.kylebeep.legacyconnector.core.worldgen.RegionChunks.readable(level, x >> 4, z >> 4)) return false;
        var below = org.kylebeep.legacyconnector.v1_7_10.bridge.BlockBridge.legacyBlock(level.getBlockState(new net.minecraft.core.BlockPos(x, y - 1, z)));
        return below == legacyconnector.v1_7_10.net.minecraft.init.Blocks.grass || below.isLeaves(mcc$get$worldObj(this), x, y - 1, z);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(18, Byte.valueOf((byte) 0));
    }

    /** View of a modern cat or ocelot. */
    public EntityOcelot(net.minecraft.world.entity.LivingEntity modern) {
        super(modern);
    }

    /** The cat skin (0 wild ocelot, 1 black, 2 red, 3 siamese), kept in watcher slot 18 as in 1.7.10. */
    public int getTameSkin() {
        if (mcc$entity instanceof net.minecraft.world.entity.animal.Cat && !mcc$hosted()) return 1;
        if (mcc$entity instanceof net.minecraft.world.entity.animal.Ocelot && !mcc$hosted()) return 0;
        return dataWatcher.getWatchableObjectByte(18);
    }

    public void setTameSkin(int skin) {
        dataWatcher.updateObject(18, Byte.valueOf((byte) skin));
    }

    @Override
    protected void writeEntityToNBT(legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("CatType", getTameSkin());
    }

    @Override
    protected void readEntityFromNBT(legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setTameSkin(tag.getInteger("CatType"));
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        return null;
    }

    /** 1.7.10 and 1.6.4: a wild one does after two minutes; 1.5.2 and older: a wild one of any age. */
    @Override
    protected boolean canDespawn() {
        return !isTamed() && (mcc$get$ticksExisted(this) > 2400 || legacyconnector.v1_6_4.net.minecraft.util.Ids.before16(getClass()));
    }
}
