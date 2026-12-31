package legacyconnector.v1_12_2.net.minecraft.entity.item;

import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.init.SoundEvents;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.EnumParticleTypes;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/**
 * 1.12.2 eye of ender: flies toward a target. A mod's subclass runs this flight itself on its host; a view of the game's own eye is moved by the
 * modern game.
 */
public class EntityEnderEye extends legacyconnector.v1_12_2.net.minecraft.entity.Entity {
    private double targetX;
    private double targetY;
    private double targetZ;
    private int despawnTimer;
    private boolean shatterOrDrop;

    public EntityEnderEye(World world) {
        super(world);
        mcc$kindSize(0.25F, 0.25F);
    }

    public EntityEnderEye(World world, double x, double y, double z) {
        this(world);
        setPosition(x, y, z);
        var m = mcc$self();
        if (m != null) m.setItem(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ENDER_EYE));
    }

    protected EntityEnderEye(net.minecraft.world.entity.Entity modern) {
        super(modern);
    }

    protected net.minecraft.world.entity.projectile.EyeOfEnder mcc$self() {
        return !mcc$hosted() && mcc$entity instanceof net.minecraft.world.entity.projectile.EyeOfEnder m ? m : null;
    }

    @Override
    protected void entityInit() {
    }

    @Override
    public boolean isInRangeToRenderDist(double distanceSq) {
        double d = getEntityBoundingBox().getAverageEdgeLength() * 4.0D;
        if (Double.isNaN(d)) d = 4.0D;
        d *= 64.0D;
        return distanceSq < d * d;
    }

    /** Aims the eye at a place: a point 12 blocks on the way and 8 up when it is farther off than that, else the place itself. */
    public void moveTowards(BlockPos pos) {
        double x = pos.getX(), z = pos.getZ();
        double dx = x - mcc$x(), dz = z - mcc$z();
        float dist = MathHelper.sqrt(dx * dx + dz * dz);
        if (dist > 12.0F) {
            targetX = mcc$x() + dx / dist * 12.0D;
            targetZ = mcc$z() + dz / dist * 12.0D;
            targetY = mcc$y() + 8.0D;
        } else {
            targetX = x;
            targetY = pos.getY();
            targetZ = z;
        }
        despawnTimer = 0;
        shatterOrDrop = rand.nextInt(5) > 0;
        var m = mcc$self();
        if (m != null) m.signalTo(pos.mcc$modern());
    }

    /** Client: the first speed the server tells also turns the eye the way it flies. */
    @Override
    public void setVelocity(double x, double y, double z) {
        super.setVelocity(x, y, z);
        if (mcc$get$prevRotationPitch(this) != 0.0F || mcc$get$prevRotationYaw(this) != 0.0F) return;
        float yaw = (float) (MathHelper.atan2(x, z) * 57.2957763671875D);
        float pitch = (float) (MathHelper.atan2(y, MathHelper.sqrt(x * x + z * z)) * 57.2957763671875D);
        mcc$set$rotationYaw(this, yaw);
        mcc$set$rotationPitch(this, pitch);
        mcc$set$prevRotationYaw(this, yaw);
        mcc$set$prevRotationPitch(this, pitch);
    }

    @Override
    public void onUpdate() {
        if (!mcc$hosted()) { // the game flies its own
            super.onUpdate();
            return;
        }
        mcc$set$lastTickPosX(this, mcc$x());
        mcc$set$lastTickPosY(this, mcc$y());
        mcc$set$lastTickPosZ(this, mcc$z());
        super.onUpdate();
        World world = mcc$world();
        double mx = mcc$get$motionX(this), my = mcc$get$motionY(this), mz = mcc$get$motionZ(this);
        double x = mcc$x() + mx, y = mcc$y() + my, z = mcc$z() + mz;
        mcc$set$posX(this, x);
        mcc$set$posY(this, y);
        mcc$set$posZ(this, z);

        float horizontal = MathHelper.sqrt(mx * mx + mz * mz);
        float yaw = (float) (MathHelper.atan2(mx, mz) * 57.2957763671875D);
        float pitch = (float) (MathHelper.atan2(my, horizontal) * 57.2957763671875D);
        float prevPitch = mcc$get$prevRotationPitch(this), prevYaw = mcc$get$prevRotationYaw(this);
        while (pitch - prevPitch < -180.0F) prevPitch -= 360.0F;
        while (pitch - prevPitch >= 180.0F) prevPitch += 360.0F;
        while (yaw - prevYaw < -180.0F) prevYaw -= 360.0F;
        while (yaw - prevYaw >= 180.0F) prevYaw += 360.0F;
        mcc$set$prevRotationPitch(this, prevPitch);
        mcc$set$prevRotationYaw(this, prevYaw);
        mcc$set$rotationPitch(this, prevPitch + (pitch - prevPitch) * 0.2F);
        mcc$set$rotationYaw(this, prevYaw + (yaw - prevYaw) * 0.2F);

        boolean server = !world.isRemote;
        if (server) {
            double dx = targetX - x, dz = targetZ - z;
            float left = (float) Math.sqrt(dx * dx + dz * dz);
            float angle = (float) MathHelper.atan2(dz, dx);
            double speed = horizontal + (left - horizontal) * 0.0025D;
            if (left < 1.0F) {
                speed *= 0.8D;
                my *= 0.8D;
            }
            mx = Math.cos(angle) * speed;
            mz = Math.sin(angle) * speed;
            my += (y < targetY ? 1.0D - my : -1.0D - my) * 0.014999999664723873D;
            mcc$set$motionX(this, mx);
            mcc$set$motionY(this, my);
            mcc$set$motionZ(this, mz);
        }

        if (isInWater()) {
            for (int i = 0; i < 4; ++i) {
                world.spawnParticle(EnumParticleTypes.WATER_BUBBLE, x - mx * 0.25D, y - my * 0.25D, z - mz * 0.25D, mx, my, mz);
            }
        } else {
            world.spawnParticle(EnumParticleTypes.PORTAL, x - mx * 0.25D + rand.nextDouble() * 0.6D - 0.3D, y - my * 0.25D - 0.5D,
                    z - mz * 0.25D + rand.nextDouble() * 0.6D - 0.3D, mx, my, mz);
        }

        if (!server) return;
        setPosition(x, y, z);
        if (++despawnTimer <= 80) return;
        playSound(SoundEvents.ENTITY_ENDEREYE_DEATH, 1.0F, 1.0F);
        setDead();
        if (shatterOrDrop) world.spawnEntity(new EntityItem(world, x, y, z, new ItemStack(Items.ENDER_EYE)));
        else world.playEvent(2003, new BlockPos(this), 0);
    }

    @Override
    protected void readEntityFromNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
    }

    @Override
    protected void writeEntityToNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
    }

    @Override
    public float getBrightness() {
        return 1.0F;
    }

    @Override
    public boolean canBeAttackedWithItem() {
        return false;
    }

    /** It glows. */
    @Override
    public int getBrightnessForRender() {
        return 15728880;
    }
}
