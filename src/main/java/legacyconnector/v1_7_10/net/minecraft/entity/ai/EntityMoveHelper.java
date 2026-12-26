package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;
import net.minecraft.world.entity.Mob;

/** Legacy move helper over the host's move control (ticked by the host unless a mod subclass replaces it). */
public class EntityMoveHelper {
    protected final EntityLiving entity;
    protected double posX;
    protected double posY;
    protected double posZ;
    protected double speed;
    protected boolean update;

    public EntityMoveHelper(EntityLiving entity) {
        this.entity = entity;
    }

    /** The host's mob; null for a helper that moves nothing (a player's, see the 1.5.2 facade of EntityLivingBase). */
    private Mob mob() {
        return entity != null && entity.mcc$entity instanceof Mob m ? m : null;
    }

    public boolean isUpdating() {
        Mob m = mob();
        return getClass() == EntityMoveHelper.class && m != null ? m.getMoveControl().hasWanted() : update;
    }

    public double getSpeed() {
        return speed;
    }

    public void setMoveTo(double x, double y, double z, double speed) {
        this.posX = x;
        this.posY = y;
        this.posZ = z;
        this.speed = speed;
        this.update = true;
        Mob m = mob();
        if (m != null && getClass() == EntityMoveHelper.class) m.getMoveControl().setWantedPosition(x, y, z, speed);
    }

    /**
     * Walks towards the wanted position. The mob's modern move control does it each tick after the AI; a mod's own AI may run it itself, and a
     * mod's helper class that hands on to this gets 1.7.10's movement (its position never reached the modern control).
     */
    public void onUpdateMoveHelper() {
        Mob m = mob();
        if (m == null) return;
        if (getClass() == EntityMoveHelper.class) {
            entity.setMoveForward(0.0F); // the first thing the old one did: a mob with nowhere to go stops
            m.getMoveControl().tick();
            entity.mcc$ranHelper(1, false);
            return;
        }
        entity.setMoveForward(0.0F);
        if (!update) return;
        update = false;
        double dx = posX - m.getX();
        double dz = posZ - m.getZ();
        double dy = posY - net.minecraft.util.Mth.floor(m.getBoundingBox().minY + 0.5D);
        if (dx * dx + dy * dy + dz * dz < 2.500000277905201E-7D) return;
        float yaw = (float) (Math.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$set$rotationYaw(entity,
                limitAngle(legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$rotationYaw(entity), yaw, 30.0F));
        entity.setAIMoveSpeed((float) (speed
                * entity.getEntityAttribute(legacyconnector.v1_7_10.net.minecraft.entity.SharedMonsterAttributes.movementSpeed).getAttributeValue()));
        if (dy > 0.0D && dx * dx + dz * dz < 1.0D) entity.getJumpHelper().setJumping();
    }

    /** Turns {@code current} towards {@code target} by at most {@code maxChange} degrees. */
    protected float limitAngle(float current, float target, float maxChange) {
        float diff = legacyconnector.v1_7_10.net.minecraft.util.MathHelper.wrapAngleTo180_float(target - current);
        if (diff > maxChange) diff = maxChange;
        if (diff < -maxChange) diff = -maxChange;
        return current + diff;
    }
}
