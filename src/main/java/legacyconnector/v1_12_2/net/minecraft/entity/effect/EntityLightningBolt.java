package legacyconnector.v1_12_2.net.minecraft.entity.effect;

import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.EnumDifficulty;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/**
 * A lightning bolt: a view of the modern bolt ({@code effectOnly} bolts make no fire and hurt nothing). A mod's own kind of bolt is no view: it runs the
 * update of 1.12.2 below, and the game draws a bolt beside it ({@code WeatherEffects1122}).
 */
public class EntityLightningBolt extends EntityWeatherEffect {
    /** Phantom: the seed of the bolt's shape (the modern bolt's). */
    @Deprecated
    public long boltVertex;
    private long mcc$local_boltVertex = new java.util.Random().nextLong();
    private int lightningState = 2;
    private int boltLivingTime = 1;
    private boolean effectOnly;

    public static long mcc$get$boltVertex(EntityLightningBolt e) {
        return e.mcc$entity instanceof net.minecraft.world.entity.LightningBolt bolt ? bolt.seed : e.mcc$local_boltVertex;
    }

    public static void mcc$set$boltVertex(EntityLightningBolt e, long v) {
        e.mcc$local_boltVertex = v;
    }

    public EntityLightningBolt(World world, double x, double y, double z, boolean effectOnly) {
        super(world);
        setLocationAndAngles(x, y, z, 0.0F, 0.0F);
        this.effectOnly = effectOnly;
        boltLivingTime = rand.nextInt(3) + 1;
        if (mcc$entity instanceof net.minecraft.world.entity.LightningBolt bolt) bolt.setVisualOnly(effectOnly);
        if (!mcc$hosted() || effectOnly || world == null || world.isRemote || !world.getGameRules().getBoolean("doFireTick")) return; // the game's bolt lights its own
        if (world.getDifficulty() != EnumDifficulty.NORMAL && world.getDifficulty() != EnumDifficulty.HARD) return;
        BlockPos at = new BlockPos(this);
        if (!world.isAreaLoaded(at, 10)) return;
        mcc$light(world, at);
        for (int n = 0; n < 4; ++n) mcc$light(world, at.add(rand.nextInt(3) - 1, rand.nextInt(3) - 1, rand.nextInt(3) - 1));
    }

    private static void mcc$light(World world, BlockPos at) {
        if (world.getBlockState(at).getMaterial() == Material.AIR && Blocks.FIRE.canPlaceBlockAt(world, at)) world.setBlockState(at, Blocks.FIRE.getDefaultState());
    }

    /**
     * What a mod's own kind of bolt does in a tick: one to three flashes, a fire with each new one, and everything within three blocks is struck while it
     * shines. The thunder is left out: the bolt the game draws beside it is heard already.
     */
    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!mcc$hosted()) return;
        World world = mcc$get$world(this);
        --lightningState;
        if (lightningState < 0) {
            if (boltLivingTime == 0) {
                setDead();
            } else if (lightningState < -rand.nextInt(10)) {
                --boltLivingTime;
                lightningState = 1;
                if (!effectOnly && !world.isRemote) {
                    mcc$set$boltVertex(this, rand.nextLong());
                    BlockPos at = new BlockPos(this);
                    if (world.getGameRules().getBoolean("doFireTick") && world.isAreaLoaded(at, 10)) mcc$light(world, at);
                }
            }
        }
        if (lightningState < 0) return;
        if (world.isRemote) {
            world.setLastLightningBolt(2);
            return;
        }
        if (effectOnly) return;
        double x = mcc$get$posX(this), y = mcc$get$posY(this), z = mcc$get$posZ(this);
        for (Object o : world.getEntitiesWithinAABBExcludingEntity(this, new AxisAlignedBB(x - 3.0D, y - 3.0D, z - 3.0D, x + 3.0D, y + 9.0D, z + 3.0D))) {
            var struck = (legacyconnector.v1_12_2.net.minecraft.entity.Entity) o;
            if (!legacyconnector.v1_12_2.net.minecraftforge.event.ForgeEventFactory.onEntityStruckByLightning(struck, this)) struck.onStruckByLightning(this);
        }
    }

    @Override
    protected void entityInit() {
    }

    @Override
    protected void readEntityFromNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
    }

    @Override
    protected void writeEntityToNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
    }

    public EntityLightningBolt(net.minecraft.world.entity.LightningBolt modern) {
        super(modern);
    }

    /** 1.8: a bolt that sets fires and hurts. */
    public EntityLightningBolt(World world, double x, double y, double z) {
        this(world, x, y, z, false);
    }
}
