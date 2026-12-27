package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;
import net.minecraft.world.entity.Mob;

/** Legacy look helper over the host's look control (ticked by the host unless a mod subclass replaces it). */
public class EntityLookHelper {
    protected final EntityLiving entity;

    public EntityLookHelper(EntityLiving entity) {
        this.entity = entity;
    }

    private Mob mob() {
        return entity.mcc$entity instanceof Mob m ? m : null;
    }

    public void setLookPositionWithEntity(Entity target, float yawSpeed, float pitchSpeed) {
        Mob m = mob();
        if (m != null && target != null && target.mcc$entity != null) m.getLookControl().setLookAt(target.mcc$entity, yawSpeed, pitchSpeed);
    }

    public void setLookPosition(double x, double y, double z, float yawSpeed, float pitchSpeed) {
        Mob m = mob();
        if (m != null) m.getLookControl().setLookAt(x, y, z, yawSpeed, pitchSpeed);
    }

    /** Turns the head. The host does it each tick after the mob's AI, unless the mob's own AI did it. */
    public void onUpdateLook() {
        Mob m = mob();
        if (m == null) return;
        m.getLookControl().tick();
        entity.mcc$ranHelper(2, getClass() != EntityLookHelper.class);
    }

    public boolean getIsLooking() {
        Mob m = mob();
        return m != null && m.getLookControl().isLookingAtTarget();
    }

    /** Turns {@code current} toward {@code target} by at most {@code maxDelta} degrees (the shortest way round). */
    protected float updateRotation(float current, float target, float maxDelta) {
        float delta = legacyconnector.v1_7_10.net.minecraft.util.MathHelper.wrapAngleTo180_float(target - current);
        if (delta > maxDelta) delta = maxDelta;
        if (delta < -maxDelta) delta = -maxDelta;
        return current + delta;
    }

    public double getLookPosX() {
        Mob m = mob();
        return m == null ? 0 : m.getLookControl().getWantedX();
    }

    public double getLookPosY() {
        Mob m = mob();
        return m == null ? 0 : m.getLookControl().getWantedY();
    }

    public double getLookPosZ() {
        Mob m = mob();
        return m == null ? 0 : m.getLookControl().getWantedZ();
    }

    /** Phantom: whether the mob has something to look at. */
    @Deprecated
    public boolean isLooking;

    public static boolean mcc$get$isLooking(EntityLookHelper e) {
        Mob m = e.mob();
        return m != null && m.getLookControl().isLookingAtTarget();
    }

    public static void mcc$set$isLooking(EntityLookHelper e, boolean v) {
        Mob m = e.mob();
        if (m != null) org.kylebeep.legacyconnector.v1_12_2.client.Fields1122.set(net.minecraft.world.entity.ai.control.LookControl.class, m.getLookControl(), "lookAtCooldown", v ? 2 : 0);
    }

    /** Phantom: the point the mob looks at. */
    @Deprecated
    public double posX;

    public static double mcc$get$posX(EntityLookHelper e) {
        Mob m = e.mob();
        return m == null ? 0 : m.getLookControl().getWantedX();
    }

    public static void mcc$set$posX(EntityLookHelper e, double v) {
        Mob m = e.mob();
        if (m != null) org.kylebeep.legacyconnector.v1_12_2.client.Fields1122.set(net.minecraft.world.entity.ai.control.LookControl.class, m.getLookControl(), "wantedX", v);
    }

    /** Phantom: the point the mob looks at. */
    @Deprecated
    public double posY;

    public static double mcc$get$posY(EntityLookHelper e) {
        Mob m = e.mob();
        return m == null ? 0 : m.getLookControl().getWantedY();
    }

    public static void mcc$set$posY(EntityLookHelper e, double v) {
        Mob m = e.mob();
        if (m != null) org.kylebeep.legacyconnector.v1_12_2.client.Fields1122.set(net.minecraft.world.entity.ai.control.LookControl.class, m.getLookControl(), "wantedY", v);
    }

    /** Phantom: the point the mob looks at. */
    @Deprecated
    public double posZ;

    public static double mcc$get$posZ(EntityLookHelper e) {
        Mob m = e.mob();
        return m == null ? 0 : m.getLookControl().getWantedZ();
    }

    public static void mcc$set$posZ(EntityLookHelper e, double v) {
        Mob m = e.mob();
        if (m != null) org.kylebeep.legacyconnector.v1_12_2.client.Fields1122.set(net.minecraft.world.entity.ai.control.LookControl.class, m.getLookControl(), "wantedZ", v);
    }

    /** Phantom: how far the head turns in a tick, in degrees. */
    @Deprecated
    public float deltaLookYaw;

    public static float mcc$get$deltaLookYaw(EntityLookHelper e) {
        Mob m = e.mob();
        return m != null && org.kylebeep.legacyconnector.v1_12_2.client.Fields1122.get(net.minecraft.world.entity.ai.control.LookControl.class, m.getLookControl(), "yMaxRotSpeed") instanceof Float v ? v : 0.0F;
    }

    public static void mcc$set$deltaLookYaw(EntityLookHelper e, float v) {
        Mob m = e.mob();
        if (m != null) org.kylebeep.legacyconnector.v1_12_2.client.Fields1122.set(net.minecraft.world.entity.ai.control.LookControl.class, m.getLookControl(), "yMaxRotSpeed", v);
    }

    /** Phantom: how far the head turns in a tick, in degrees. */
    @Deprecated
    public float deltaLookPitch;

    public static float mcc$get$deltaLookPitch(EntityLookHelper e) {
        Mob m = e.mob();
        return m != null && org.kylebeep.legacyconnector.v1_12_2.client.Fields1122.get(net.minecraft.world.entity.ai.control.LookControl.class, m.getLookControl(), "xMaxRotAngle") instanceof Float v ? v : 0.0F;
    }

    public static void mcc$set$deltaLookPitch(EntityLookHelper e, float v) {
        Mob m = e.mob();
        if (m != null) org.kylebeep.legacyconnector.v1_12_2.client.Fields1122.set(net.minecraft.world.entity.ai.control.LookControl.class, m.getLookControl(), "xMaxRotAngle", v);
    }
}
