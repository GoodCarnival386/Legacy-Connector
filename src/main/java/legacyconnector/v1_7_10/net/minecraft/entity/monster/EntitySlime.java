package legacyconnector.v1_7_10.net.minecraft.entity.monster;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_7_10.net.minecraft.util.MathHelper;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** 1.7.10 slime: size in watcher slot 16. */
public class EntitySlime extends EntityLiving implements IMob {
    /** View of a modern vanilla mob (mods test and cast vanilla mobs against this class). */
    public EntitySlime(net.minecraft.world.entity.LivingEntity modern) {
        super(modern);
    }

    public EntitySlime(World world) {
        super(world);
        setSlimeSize(1);
    }

    /** 1.7.10's slime rule: at night in swamps, or deep down in slime chunks (never merely because it is dark). */
    @Override
    public boolean getCanSpawnHere() {
        // during chunk generation (an override region) the live level is not read off its thread: the generic rules answer, as on 1.12.2
        if (mcc$entity == null || mcc$worldOverride != null || !(mcc$entity.level() instanceof net.minecraft.server.level.ServerLevel level)) return super.getCanSpawnHere();
        if (getSlimeSize() != 1 && level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return false;
        var pos = mcc$entity.blockPosition();
        var random = level.getRandom();
        if (level.getBiome(pos).is(net.minecraft.tags.BiomeTags.ALLOWS_SURFACE_SLIME_SPAWNS) && pos.getY() > 50 && pos.getY() < 70
                && random.nextFloat() < 0.5F && random.nextFloat() < level.getMoonBrightness()
                && level.getMaxLocalRawBrightness(pos) <= random.nextInt(8)) {
            return super.getCanSpawnHere();
        }
        var chunk = new net.minecraft.world.level.ChunkPos(pos);
        boolean slimeChunk = net.minecraft.world.level.levelgen.WorldgenRandom.seedSlimeChunk(chunk.x, chunk.z, level.getSeed(), 987234911L).nextInt(10) == 0;
        return slimeChunk && pos.getY() < 40 && random.nextInt(10) == 0 && super.getCanSpawnHere();
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(16, (byte) 1);
    }

    public int getSlimeSize() {
        if (mcc$entity instanceof net.minecraft.world.entity.monster.Slime s && !mcc$hosted()) return s.getSize();
        return dataWatcher.getWatchableObjectByte(16);
    }

    /** The sound of a jump: the big or the small squish. */
    protected String getJumpSound() {
        return "mob.slime." + (getSlimeSize() > 1 ? "big" : "small");
    }

    /** Whether the slime squishes when it jumps (every size above 0, so none of the tiniest ones in 1.7.10 terms). */
    protected boolean makesSoundOnJump() {
        return getSlimeSize() > 0;
    }

    /** The squash of the body after a landing, shown by the renderer and eased back to zero by {@link #alterSquishAmount}. */
    public float squishAmount;
    public float squishFactor;
    public float prevSquishFactor;

    /** Eases the squash of the body (each tick it keeps 60% of it). */
    protected void alterSquishAmount() {
        this.squishAmount *= 0.6F;
    }

    /** What a slime does besides living: it leaves in a peaceful world, and squashes, splashes and squishes where it lands. */
    @Override
    public void onUpdate() {
        World world = mcc$get$worldObj(this);
        if (!world.isRemote && World.mcc$get$difficultySetting(world) == legacyconnector.v1_7_10.net.minecraft.world.EnumDifficulty.PEACEFUL && getSlimeSize() > 0) {
            mcc$set$isDead(this, true);
        }
        squishFactor += (squishAmount - squishFactor) * 0.5F;
        prevSquishFactor = squishFactor;
        boolean stood = mcc$get$onGround(this);
        super.onUpdate();
        mcc$moved(world, stood, mcc$get$onGround(this));
    }

    /** The part of {@link #onUpdate} after the slime has moved: it left the ground, or came back to it. */
    final void mcc$moved(World world, boolean stood, boolean stands) {
        if (stands && !stood) {
            int size = getSlimeSize();
            for (int i = 0; i < size * 8; i++) {
                float angle = rand.nextFloat() * (float) Math.PI * 2.0F;
                float far = rand.nextFloat() * 0.5F + 0.5F;
                float dx = MathHelper.sin(angle) * size * 0.5F * far;
                float dz = MathHelper.cos(angle) * size * 0.5F * far;
                world.spawnParticle(getSlimeParticle(), mcc$get$posX(this) + dx, mcc$get$boundingBox(this).minY, mcc$get$posZ(this) + dz, 0.0D, 0.0D, 0.0D);
            }
            if (makesSoundOnLand()) playSound(getJumpSound(), getSoundVolume(), ((rand.nextFloat() - rand.nextFloat()) * 0.2F + 1.0F) / 0.8F);
            squishAmount = -0.5F;
        } else if (!stands && stood) {
            squishAmount = 1.0F;
        }
        alterSquishAmount();
        if (world.isRemote) setSize(0.6F * getSlimeSize(), 0.6F * getSlimeSize());
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F * getSlimeSize();
    }

    /** Whether landing makes the squish sound: the bigger slimes only. */
    protected boolean makesSoundOnLand() {
        return getSlimeSize() > 2;
    }

    /** Ticks between two jumps (10 to 29); subclasses shorten or lengthen it. */
    protected int getJumpDelay() {
        return (int) (Math.random() * 20.0D) + 10;
    }

    /** Damage it does to a player it touches: its size. */
    protected int getAttackStrength() {
        return getSlimeSize();
    }

    public void setSlimeSize(int size) {
        if (mcc$entity instanceof net.minecraft.world.entity.monster.Slime s && !mcc$hosted()) {
            s.setSize(size, true);
            return;
        }
        dataWatcher.updateObject(16, (byte) size);
        setSize(0.6F * size, 0.6F * size);
        setPosition(mcc$get$posX(this), mcc$get$posY(this), mcc$get$posZ(this));
    }

    /** The particle the slime leaves where it lands. */
    protected String getSlimeParticle() {
        return "slime";
    }
}
