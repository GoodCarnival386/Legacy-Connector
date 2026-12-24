package legacyconnector.v1_12_2.net.minecraft.entity.monster;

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

/** 1.12.2 polar bear: neutral, stands up to attack, defends its cubs. */
public class EntityPolarBear extends legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityAnimal {
    public EntityPolarBear(World world) {
        super(world);
        setSize(1.3F, 1.4F);
    }

    protected EntityPolarBear(net.minecraft.world.entity.LivingEntity modern) {
        super(modern);
    }

    protected net.minecraft.world.entity.animal.PolarBear mcc$self() {
        return mcc$entity instanceof net.minecraft.world.entity.animal.PolarBear m ? m : null;
    }

    /** Phantom: the standing animation (0 to 6 on the client; the one with the 0 is the tick before) and the ticks until the next warning growl. */
    @Deprecated
    public float clientSideStandAnimation0;
    private float mcc$local_clientSideStandAnimation0;
    @Deprecated
    public float clientSideStandAnimation;
    private float mcc$local_clientSideStandAnimation;
    @Deprecated
    public int warningSoundTicks;
    /** A mod's own bear: the tick the wait is over. */
    private int mcc$local_warningSoundTicks;

    public static float mcc$get$clientSideStandAnimation0(EntityPolarBear e) {
        var m = e.mcc$self();
        return m != null ? org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.POLAR_BEAR_CLIENT_SIDE_STAND_ANIMATION_0.getFloat(m) : e.mcc$local_clientSideStandAnimation0;
    }

    public static void mcc$set$clientSideStandAnimation0(EntityPolarBear e, float v) {
        var m = e.mcc$self();
        if (m != null) org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.POLAR_BEAR_CLIENT_SIDE_STAND_ANIMATION_0.set(m, v);
        else e.mcc$local_clientSideStandAnimation0 = v;
    }

    public static float mcc$get$clientSideStandAnimation(EntityPolarBear e) {
        var m = e.mcc$self();
        return m != null ? org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.POLAR_BEAR_CLIENT_SIDE_STAND_ANIMATION.getFloat(m) : e.mcc$local_clientSideStandAnimation;
    }

    public static void mcc$set$clientSideStandAnimation(EntityPolarBear e, float v) {
        var m = e.mcc$self();
        if (m != null) org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.POLAR_BEAR_CLIENT_SIDE_STAND_ANIMATION.set(m, v);
        else e.mcc$local_clientSideStandAnimation = v;
    }

    public static int mcc$get$warningSoundTicks(EntityPolarBear e) {
        var m = e.mcc$self();
        return m != null ? org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.POLAR_BEAR_WARNING_SOUND_TICKS.getInt(m) : Math.max(0, e.mcc$local_warningSoundTicks - mcc$get$ticksExisted(e));
    }

    public static void mcc$set$warningSoundTicks(EntityPolarBear e, int v) {
        var m = e.mcc$self();
        if (m != null) org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.POLAR_BEAR_WARNING_SOUND_TICKS.set(m, v);
        else e.mcc$local_warningSoundTicks = mcc$get$ticksExisted(e) + v;
    }

    private static final DataParameter<Boolean> IS_STANDING = EntityDataManager.createKey(EntityPolarBear.class, DataSerializers.BOOLEAN);

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(IS_STANDING, false);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(30.0D);
        getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(20.0D);
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.25D);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(6.0D);
    }

    public boolean isStanding() {
        var m = mcc$self();
        return m != null ? m.isStanding() : Boolean.TRUE.equals(dataManager.get(IS_STANDING));
    }

    public void setStanding(boolean standing) {
        var m = mcc$self();
        if (m != null) m.setStanding(standing);
        else dataManager.set(IS_STANDING, standing);
    }

    public float getStandingAnimationScale(float partialTicks) {
        var m = mcc$self();
        return m != null ? m.getStandingAnimationScale(partialTicks) : isStanding() ? 1.0F : 0.0F;
    }

    /** The growl that warns before the bear attacks, at most once every two seconds (the bear's tick counts the delay down). */
    protected void playWarningSound() {
        if (mcc$get$warningSoundTicks(this) > 0) return;
        playSound(legacy(SoundEvents.POLAR_BEAR_WARNING), 1.0F, getSoundPitch());
        mcc$set$warningSoundTicks(this, 40);
    }

    @Override
    public boolean attackEntityAsMob(legacyconnector.v1_12_2.net.minecraft.entity.Entity target) {
        var damage = getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE);
        boolean hit = target != null && target.attackEntityFrom(DamageSource.causeMobDamage(this), damage == null ? 6.0F : (float) damage.getAttributeValue());
        if (hit) applyEnchantments(this, target);
        return hit;
    }

    @Override
    public boolean isBreedingItem(legacyconnector.v1_12_2.net.minecraft.item.ItemStack stack) {
        return false;
    }

    @Override
    public EntityPolarBear createChild(legacyconnector.v1_12_2.net.minecraft.entity.EntityAgeable ageable) {
        return new EntityPolarBear(mcc$get$world(this));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return legacy(isChild() ? SoundEvents.POLAR_BEAR_AMBIENT_BABY : SoundEvents.POLAR_BEAR_AMBIENT);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return legacy(SoundEvents.POLAR_BEAR_HURT);
    }

    @Override
    protected SoundEvent getDeathSound() {
        return legacy(SoundEvents.POLAR_BEAR_DEATH);
    }

    @Override
    protected ResourceLocation getLootTable() {
        return new ResourceLocation("minecraft", "entities/polar_bear");
    }
}
