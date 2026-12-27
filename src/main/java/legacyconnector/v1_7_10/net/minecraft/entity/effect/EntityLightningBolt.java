package legacyconnector.v1_7_10.net.minecraft.entity.effect;

import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.util.MathHelper;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A lightning strike. Adding it to the world strikes the modern lightning bolt at its position. */
public class EntityLightningBolt extends EntityWeatherEffect {
    private int lightningState = 2;
    /** What the bolt's shape is drawn from. */
    public long boltVertex;
    private int boltLivingTime;

    public EntityLightningBolt(World world, double x, double y, double z) {
        super(world);
        setLocationAndAngles(x, y, z, 0.0F, 0.0F);
        boltVertex = rand.nextLong();
        boltLivingTime = rand.nextInt(3) + 1;
        if (!mcc$ownUpdate() || world.isRemote || !world.getGameRules().getGameRuleBooleanValue("doFireTick")) return; // the modern bolt lights its own fires
        var difficulty = World.mcc$get$difficultySetting(world);
        if (difficulty != legacyconnector.v1_7_10.net.minecraft.world.EnumDifficulty.NORMAL && difficulty != legacyconnector.v1_7_10.net.minecraft.world.EnumDifficulty.HARD) return;
        int i = MathHelper.floor_double(x), j = MathHelper.floor_double(y), k = MathHelper.floor_double(z);
        if (!world.doChunksNearChunkExist(i, j, k, 10)) return;
        mcc$light(world, i, j, k);
        for (int n = 0; n < 4; ++n) mcc$light(world, i + rand.nextInt(3) - 1, j + rand.nextInt(3) - 1, k + rand.nextInt(3) - 1);
    }

    private static void mcc$light(World world, int x, int y, int z) {
        if (world.getBlock(x, y, z).getMaterial() == legacyconnector.v1_7_10.net.minecraft.block.material.Material.air && Blocks.fire.canPlaceBlockAt(world, x, y, z)) {
            var site = org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSitesWorld.LIGHTNING_FIRE; // coremods sat in this very code
            if (!site.active() || !site.stands(world, x, y, z, Blocks.fire)) world.setBlock(x, y, z, Blocks.fire);
        }
    }

    /**
     * What a mod's bolt with an update of its own asks for with {@code super.onUpdate()}: one to three flashes, a fire with each new one, and everything within
     * three blocks is struck while it shines. The thunder is left out: the bolt the game draws beside it is heard already.
     */
    @Override
    public void onUpdate() {
        super.onUpdate();
        if (mcc$hosted() || !mcc$ownUpdate()) return;
        World world = mcc$get$worldObj(this);
        double x = mcc$get$posX(this), y = mcc$get$posY(this), z = mcc$get$posZ(this);
        --lightningState;
        if (lightningState < 0) {
            if (boltLivingTime == 0) {
                setDead();
            } else if (lightningState < -rand.nextInt(10)) {
                --boltLivingTime;
                lightningState = 1;
                boltVertex = rand.nextLong();
                int i = MathHelper.floor_double(x), j = MathHelper.floor_double(y), k = MathHelper.floor_double(z);
                if (!world.isRemote && world.getGameRules().getGameRuleBooleanValue("doFireTick") && world.doChunksNearChunkExist(i, j, k, 10)) mcc$light(world, i, j, k);
            }
        }
        if (lightningState < 0) return;
        if (world.isRemote) {
            World.mcc$set$lastLightningBolt(world, 2);
            return;
        }
        var near = legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB.getBoundingBox(x - 3.0D, y - 3.0D, z - 3.0D, x + 3.0D, y + 9.0D, z + 3.0D);
        for (Object o : world.getEntitiesWithinAABBExcludingEntity(this, near)) {
            var struck = (legacyconnector.v1_7_10.net.minecraft.entity.Entity) o;
            if (!legacyconnector.v1_7_10.net.minecraftforge.event.ForgeEventFactory.onEntityStruckByLightning(struck, this)) struck.onStruckByLightning(this);
        }
    }

    /** View of a modern lightning bolt (the bolt handed to {@code onStruckByLightning}). */
    public EntityLightningBolt(net.minecraft.world.entity.LightningBolt modern) {
        super(modern);
    }

    /** Whether a subclass has its own {@code onUpdate} (1.7.10's lightning did all of its work there). */
    public final boolean mcc$ownUpdate() {
        for (Class<?> c = getClass(); c != null && c != EntityLightningBolt.class; c = c.getSuperclass()) {
            if (org.kylebeep.legacyconnector.util.OwnMethods.declares(c, "onUpdate")) return true;
        }
        return false;
    }

    @Override
    protected void entityInit() {
    }

    @Override
    protected void readEntityFromNBT(legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound tag) {
    }

    @Override
    protected void writeEntityToNBT(legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound tag) {
    }
}
