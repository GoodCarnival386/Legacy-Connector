package legacyconnector.v1_12_2.net.minecraft.entity.passive;

import static org.kylebeep.legacyconnector.v1_12_2.entity.Sounds1122.legacy;

import legacyconnector.v1_12_2.net.minecraft.entity.SharedMonsterAttributes;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.DataParameter;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.DataSerializers;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.EntityDataManager;
import legacyconnector.v1_12_2.net.minecraft.util.DamageSource;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.SoundEvent;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.sounds.SoundEvents;

/** 1.12.2 skeleton horse (undead). */
public class EntitySkeletonHorse extends AbstractHorse {
    public EntitySkeletonHorse(World world) {
        super(world);
        setSize(1.3964844F, 1.6F);
    }

    protected EntitySkeletonHorse(net.minecraft.world.entity.LivingEntity modern) {
        super(modern);
    }

    protected net.minecraft.world.entity.animal.horse.SkeletonHorse mcc$self() {
        return mcc$entity instanceof net.minecraft.world.entity.animal.horse.SkeletonHorse m ? m : null;
    }

    /** Phantom: how long the skeleton trap has been waiting (it disappears after 18000 ticks). */
    @Deprecated
    public int skeletonTrapTime;
    private int mcc$local_skeletonTrapTime;

    public static int mcc$get$skeletonTrapTime(EntitySkeletonHorse e) {
        var m = e.mcc$self();
        return m != null ? org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.SKELETON_HORSE_SKELETON_TRAP_TIME.getInt(m) : e.mcc$local_skeletonTrapTime;
    }

    public static void mcc$set$skeletonTrapTime(EntitySkeletonHorse e, int v) {
        var m = e.mcc$self();
        if (m != null) org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.SKELETON_HORSE_SKELETON_TRAP_TIME.set(m, v);
        else e.mcc$local_skeletonTrapTime = v;
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.entity.EnumCreatureAttribute getCreatureAttribute() {
        return legacyconnector.v1_12_2.net.minecraft.entity.EnumCreatureAttribute.UNDEAD;
    }

    public boolean isTrap() {
        var h = mcc$self();
        return h != null ? h.isTrap() : mcc$trap;
    }

    public void setTrap(boolean trap) {
        var h = mcc$self();
        if (h != null) h.setTrap(trap);
        else mcc$trap = trap;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return legacy(SoundEvents.SKELETON_HORSE_AMBIENT);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return legacy(SoundEvents.SKELETON_HORSE_HURT);
    }

    @Override
    protected SoundEvent getDeathSound() {
        return legacy(SoundEvents.SKELETON_HORSE_DEATH);
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.entity.EntityAgeable createChild(legacyconnector.v1_12_2.net.minecraft.entity.EntityAgeable ageable) {
        return new EntitySkeletonHorse(mcc$get$world(this));
    }

    @Override
    protected ResourceLocation getLootTable() {
        return new ResourceLocation("minecraft", "entities/skeleton_horse");
    }

    private boolean mcc$trap;

    @Override
    public void writeEntityToNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        if (mcc$self() != null && mcc$ownTag(tag)) return;
        tag.setBoolean("SkeletonTrap", isTrap());
        tag.setInteger("SkeletonTrapTime", mcc$get$skeletonTrapTime(this));
    }

    @Override
    public void readEntityFromNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        if (mcc$self() != null && mcc$ownTag(tag)) return;
        setTrap(tag.getBoolean("SkeletonTrap"));
        mcc$set$skeletonTrapTime(this, tag.getInteger("SkeletonTrapTime"));
    }
}
