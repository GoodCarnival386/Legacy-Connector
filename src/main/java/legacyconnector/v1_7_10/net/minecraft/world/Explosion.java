package legacyconnector.v1_7_10.net.minecraft.world;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;

/**
 * An explosion. One a mod makes itself is carried out by a modern one: {@link #doExplosionA} finds the blocks and hurts entities, {@link #doExplosionB} breaks the
 * blocks and plays the sound. {@link World#newExplosion} returns one that already happened.
 */
public class Explosion {
    public boolean isFlaming;
    public boolean isSmoking = true;
    public double explosionX;
    public double explosionY;
    public double explosionZ;
    public Entity exploder;
    public float explosionSize;
    public List affectedBlockPositions = new ArrayList();
    private final World mcc$world;
    private final java.util.Map<Object, Object> mcc$pushed = new java.util.HashMap<>();

    public Explosion(World world, Entity exploder, double x, double y, double z, float size) {
        this.mcc$world = world;
        this.exploder = exploder;
        this.explosionX = x;
        this.explosionY = y;
        this.explosionZ = z;
        this.explosionSize = size;
    }

    /** What the modern level just carried out: the blocks it took and the players it pushed. */
    Explosion mcc$happened(net.minecraft.world.level.Explosion modern, boolean fire, boolean smoke) {
        isFlaming = fire;
        isSmoking = smoke;
        mcc$read(modern);
        return this;
    }

    private void mcc$read(net.minecraft.world.level.Explosion modern) {
        affectedBlockPositions.clear();
        for (var p : modern.getToBlow()) affectedBlockPositions.add(new ChunkPosition(p.getX(), p.getY(), p.getZ()));
        mcc$pushed.clear();
        for (var e : modern.getHitPlayers().entrySet()) {
            var v = e.getValue();
            mcc$pushed.put(org.kylepitcock.legacyconnector.v1_7_10.bridge.EntityBridge.wrap(e.getKey()),
                    legacyconnector.v1_7_10.net.minecraft.util.Vec3.createVectorHelper(v.x, v.y, v.z));
        }
    }

    /** Made anew for each half: mods change the public fields and the list of blocks in between. */
    private net.minecraft.world.level.Explosion mcc$modern(net.minecraft.world.level.Level level, boolean withBlocks) {
        List<net.minecraft.core.BlockPos> blocks = new ArrayList<>();
        if (withBlocks) {
            for (Object o : affectedBlockPositions) if (o instanceof ChunkPosition p) blocks.add(new net.minecraft.core.BlockPos(p.chunkPosX, p.chunkPosY, p.chunkPosZ));
        }
        return new net.minecraft.world.level.Explosion(level, exploder == null ? null : exploder.mcc$entity(), explosionX, explosionY, explosionZ, explosionSize, isFlaming,
                isSmoking ? net.minecraft.world.level.Explosion.BlockInteraction.DESTROY_WITH_DECAY : net.minecraft.world.level.Explosion.BlockInteraction.KEEP, blocks);
    }

    /** Finds the blocks to destroy, and hurts and pushes the entities in range. Nothing in a generation region. */
    public void doExplosionA() {
        var level = mcc$world == null ? null : mcc$world.mcc$liveLevel();
        if (level == null) return;
        var modern = mcc$modern(level, false);
        modern.explode();
        mcc$read(modern);
    }

    /** Breaks the blocks of {@link #affectedBlockPositions} and sets fire where the explosion does, with the sound and (on a client) the particles. */
    public void doExplosionB(boolean spawnParticles) {
        var level = mcc$world == null ? null : mcc$world.mcc$liveLevel();
        if (level == null) return;
        mcc$modern(level, true).finalizeExplosion(spawnParticles);
        // the modern server leaves the sound to its explosion packet; the legacy one played it here
        if (!level.isClientSide) {
            level.playSound(null, explosionX, explosionY, explosionZ, net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE, net.minecraft.sounds.SoundSource.BLOCKS, 4.0F,
                    (1.0F + (level.random.nextFloat() - level.random.nextFloat()) * 0.2F) * 0.7F);
        }
    }

    /** Player -> knockback vector (Vec3) of the blast. */
    public java.util.Map func_77277_b() {
        return mcc$pushed;
    }

    public legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase getExplosivePlacedBy() {
        if (exploder != null && exploder.mcc$entity() instanceof net.minecraft.world.entity.item.PrimedTnt tnt && tnt.getOwner() != null) {
            return org.kylepitcock.legacyconnector.v1_7_10.bridge.EntityBridge.wrap(tnt.getOwner()) instanceof legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase by ? by : null;
        }
        return exploder instanceof legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase living ? living : null;
    }
}
