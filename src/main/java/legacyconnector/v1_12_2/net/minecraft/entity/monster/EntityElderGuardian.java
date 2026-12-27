package legacyconnector.v1_12_2.net.minecraft.entity.monster;

import static org.kylebeep.legacyconnector.v1_12_2.entity.Sounds1122.legacy;

import legacyconnector.v1_12_2.net.minecraft.entity.SharedMonsterAttributes;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.DataParameter;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.DataSerializers;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.EntityDataManager;
import legacyconnector.v1_12_2.net.minecraft.util.DamageSource;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.SoundEvent;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.sounds.SoundEvents;

/** 1.12.2 elder guardian. */
public class EntityElderGuardian extends EntityGuardian {
    public EntityElderGuardian(World world) {
        super(world);
        mcc$kindSize(1.9975F, 1.9975F);
        enablePersistence();
        if (wander != null) wander.setExecutionChance(400);
    }

    protected EntityElderGuardian(net.minecraft.world.entity.LivingEntity modern) {
        super(modern);
    }

    protected net.minecraft.world.entity.monster.ElderGuardian mcc$self() {
        return mcc$entity instanceof net.minecraft.world.entity.monster.ElderGuardian m ? m : null;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(80.0D);
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.30000001192092896D);
        getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(8.0D);
    }

    /** Draws the spikes all the way out at once (1.12.2: the elder guardian the curse shows on the screen). */
    public void setGhost() {
        mcc$set$clientSideSpikesAnimation(this, 1.0F);
        mcc$set$clientSideSpikesAnimationO(this, 1.0F);
    }

    /** Every minute the players within fifty blocks grow too tired to dig, and see it; and it stays near the place where it first was. */
    @Override
    @SuppressWarnings("unchecked")
    protected void updateAITasks() {
        super.updateAITasks();
        if (!mcc$hosted()) return;
        if ((mcc$get$ticksExisted(this) + getEntityId()) % 1200 == 0) {
            var tired = legacyconnector.v1_12_2.net.minecraft.init.MobEffects.MINING_FATIGUE;
            java.util.List<EntityPlayerMP> near = mcc$world().getPlayers(EntityPlayerMP.class,
                    p -> getDistanceSq((EntityPlayerMP) p) < 2500.0D && EntityPlayerMP.mcc$get$interactionManager((EntityPlayerMP) p).survivalOrAdventure());
            for (EntityPlayerMP player : near) {
                var has = player.isPotionActive(tired) ? player.getActivePotionEffect(tired) : null;
                if (has != null && has.getAmplifier() >= 2 && has.getDuration() >= 1200) continue;
                EntityPlayerMP.mcc$get$connection(player).sendPacket(new legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketChangeGameState(10, 0.0F));
                player.addPotionEffect(new legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect(tired, 6000, 2));
            }
        }
        if (!hasHome()) setHomePosAndDistance(new legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos(this), 16);
    }

    @Override
    public int getAttackDuration() {
        return 60;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isInWater() ? legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.ENTITY_ELDER_GUARDIAN_AMBIENT : legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.ENTITY_ELDERGUARDIAN_AMBIENTLAND;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return isInWater() ? legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.ENTITY_ELDER_GUARDIAN_HURT : legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.ENTITY_ELDER_GUARDIAN_HURT_LAND;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return isInWater() ? legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.ENTITY_ELDER_GUARDIAN_DEATH : legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.ENTITY_ELDER_GUARDIAN_DEATH_LAND;
    }

    @Override
    protected SoundEvent getFlopSound() {
        return legacy(SoundEvents.ELDER_GUARDIAN_FLOP);
    }

    @Override
    protected ResourceLocation getLootTable() {
        return new ResourceLocation("minecraft", "entities/elder_guardian");
    }
}
