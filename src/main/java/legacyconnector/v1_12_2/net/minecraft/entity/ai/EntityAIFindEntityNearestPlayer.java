package legacyconnector.v1_12_2.net.minecraft.entity.ai;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import org.kylebeep.legacyconnector.v1_12_2.entity.EntityQueries1122;

/** Targets the nearest player in follow range (mobs without the creature AI, like slimes). */
public class EntityAIFindEntityNearestPlayer extends EntityAIBase {
    private final EntityLiving entityLiving;
    private EntityLivingBase entityTarget;

    public EntityAIFindEntityNearestPlayer(EntityLiving entity) {
        this.entityLiving = entity;
    }

    @Override
    public boolean shouldExecute() {
        var level = entityLiving.mcc$entity == null ? null : entityLiving.mcc$entity.level();
        if (level == null) return false;
        double d = maxTargetRange();
        var found = EntityQueries1122.within(level, entityLiving.getEntityBoundingBox().grow(d, 4.0D, d), EntityPlayer.class, entityLiving, this::mcc$noticed);
        if (found.isEmpty()) return false;
        found.sort(new EntityAINearestAttackableTarget.Sorter(entityLiving));
        entityTarget = found.get(0);
        return true;
    }

    /** Whether the player is near enough to be noticed (nearer when sneaking or invisible) and in sight. */
    private boolean mcc$noticed(EntityPlayer p) {
        if (legacyconnector.v1_12_2.net.minecraft.entity.player.PlayerCapabilities.mcc$get$disableDamage(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer.mcc$get$capabilities(p))) return false;
        double range = maxTargetRange();
        if (p.isSneaking()) range *= 0.800000011920929D;
        if (p.isInvisible()) range *= 0.7F * Math.max(p.getArmorVisibility(), 0.1F);
        return p.getDistance(entityLiving) <= range && EntityAITarget.isSuitableTarget(entityLiving, p, false, true);
    }

    @Override
    public boolean shouldContinueExecuting() {
        EntityLivingBase t = entityLiving.getAttackTarget();
        if (t == null || !t.isEntityAlive()) return false;
        if (t instanceof EntityPlayer p && (p.isCreative() || legacyconnector.v1_12_2.net.minecraft.entity.player.PlayerCapabilities.mcc$get$disableDamage(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer.mcc$get$capabilities(p)))) return false;
        if (entityLiving.getTeam() != null && t.getTeam() == entityLiving.getTeam()) return false;
        double d = maxTargetRange();
        return entityLiving.getDistanceSq(t) <= d * d;
    }

    @Override
    public void startExecuting() {
        entityLiving.setAttackTarget(entityTarget);
    }

    @Override
    public void resetTask() {
        entityLiving.setAttackTarget(null);
    }

    protected double maxTargetRange() {
        var a = entityLiving.getEntityAttribute(legacyconnector.v1_12_2.net.minecraft.entity.SharedMonsterAttributes.FOLLOW_RANGE);
        return a == null ? 16.0D : a.getAttributeValue();
    }
}
