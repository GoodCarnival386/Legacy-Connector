package legacyconnector.v1_12_2.net.minecraft.tileentity;

import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2's note block tile entity: the note (0-24) and playing it with the instrument of the block below (mods' note blocks extend it). */
public class TileEntityNote extends TileEntity implements org.kylebeep.legacyconnector.v1_12_2.bridge.TileViews1122.Refreshable, org.kylebeep.legacyconnector.core.flatten.ToldByTile.OfBlock {
    /** Phantom: redirected to {@link #mcc$get$note}/{@link #mcc$set$note}. */
    @Deprecated
    public byte note;
    /** Phantom: redirected to {@link #mcc$get$previousRedstoneState}/{@link #mcc$set$previousRedstoneState}. */
    @Deprecated
    public boolean previousRedstoneState;
    private byte mcc$note;
    private boolean mcc$powered;
    /** Where the note block of the game is that this was handed out for, which keeps both in its state; null for a tile of its own. */
    private net.minecraft.core.BlockPos mcc$block;

    public static byte mcc$get$note(TileEntityNote e) {
        return e.mcc$block != null && e.world != null ? org.kylebeep.legacyconnector.core.NoteState.note(e.world.mcc$access(), e.mcc$block, e.mcc$note) : e.mcc$note;
    }

    public static void mcc$set$note(TileEntityNote e, byte value) {
        e.mcc$note = value;
        if (e.mcc$block != null && e.world != null) org.kylebeep.legacyconnector.core.NoteState.setNote(e.world.mcc$access(), e.mcc$block, value);
    }

    public static boolean mcc$get$previousRedstoneState(TileEntityNote e) {
        return e.mcc$block != null && e.world != null ? org.kylebeep.legacyconnector.core.NoteState.powered(e.world.mcc$access(), e.mcc$block, e.mcc$powered) : e.mcc$powered;
    }

    public static void mcc$set$previousRedstoneState(TileEntityNote e, boolean value) {
        e.mcc$powered = value;
        if (e.mcc$block != null && e.world != null) org.kylebeep.legacyconnector.core.NoteState.setPowered(e.world.mcc$access(), e.mcc$block, value);
    }

    /** A mod takes the tile to another place: it carries its note there, and what the block there says is not its own. */
    @Override
    public void setPos(BlockPos pos) {
        if (mcc$block != null && (pos.getX() != mcc$block.getX() || pos.getY() != mcc$block.getY() || pos.getZ() != mcc$block.getZ())) mcc$letGo();
        super.setPos(pos);
    }

    @Override
    public void setWorld(World world) {
        if (mcc$block != null && this.world != null && (world == null || world.mcc$access() != this.world.mcc$access())) mcc$letGo();
        super.setWorld(world);
    }

    private void mcc$letGo() {
        mcc$note = mcc$get$note(this);
        mcc$powered = mcc$get$previousRedstoneState(this);
        mcc$block = null;
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setByte("note", mcc$get$note(this));
        compound.setBoolean("powered", mcc$get$previousRedstoneState(this));
        return compound;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        mcc$set$note(this, (byte) Math.max(0, Math.min(24, compound.getByte("note"))));
        mcc$set$previousRedstoneState(this, compound.getBoolean("powered"));
    }

    /** A view of a game note block (it keeps its note in the block state): the fields are that state from here on. */
    @Override
    public void mcc$refresh() {
        // through the accessor: during generation that is the generation region (a worker must never read the real level)
        var level = world == null ? null : world.mcc$access();
        if (level == null || pos == null) return;
        var at = new net.minecraft.core.BlockPos(pos.getX(), pos.getY(), pos.getZ());
        var state = level.getBlockState(at);
        mcc$block = state.hasProperty(net.minecraft.world.level.block.NoteBlock.NOTE) ? at : null;
        if (mcc$block == null) return;
        mcc$note = state.getValue(net.minecraft.world.level.block.NoteBlock.NOTE).byteValue();
        mcc$powered = state.getValue(net.minecraft.world.level.block.NoteBlock.POWERED);
    }

    @Override
    public void mcc$from(net.minecraft.world.level.block.state.BlockState state) {
        if (state.hasProperty(net.minecraft.world.level.block.NoteBlock.NOTE)) mcc$note = state.getValue(net.minecraft.world.level.block.NoteBlock.NOTE).byteValue();
    }

    @Override
    public net.minecraft.world.level.block.state.BlockState mcc$told(net.minecraft.world.level.block.state.BlockState now) {
        return org.kylebeep.legacyconnector.core.flatten.ToldByTile.note(now, mcc$get$note(this));
    }

    /** One note higher (24 wraps to 0), unless a mod's handler of the change says no or names another. */
    public void changePitch() {
        byte old = mcc$get$note(this);
        mcc$set$note(this, (byte) ((old + 1) % 25));
        if (!legacyconnector.v1_12_2.net.minecraftforge.common.ForgeHooks.onNoteChange(this, old)) return;
        markDirty();
    }

    /** Plays the note when the block above is air: the instrument of the block below, the pitch of the note, and a note particle. */
    public void triggerNote(World worldIn, BlockPos posIn) {
        var level = worldIn == null ? null : worldIn.mcc$liveLevel(); // no sound while a chunk generates
        if (level == null) return;
        var p = new net.minecraft.core.BlockPos(posIn.getX(), posIn.getY(), posIn.getZ());
        if (!level.getBlockState(p.above()).isAir()) return;
        var instrument = level.getBlockState(p.below()).instrument();
        byte note = mcc$get$note(this);
        float pitch = net.minecraft.world.level.block.NoteBlock.getPitchFromNote(note);
        level.playSound(null, p, instrument.getSoundEvent().value(), net.minecraft.sounds.SoundSource.RECORDS, 3.0F, pitch);
        if (level instanceof net.minecraft.server.level.ServerLevel server) {
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.NOTE, p.getX() + 0.5D, p.getY() + 1.2D, p.getZ() + 0.5D, 0, (double) note / 24.0D, 0.0D, 0.0D, 1.0D);
        }
    }
}
