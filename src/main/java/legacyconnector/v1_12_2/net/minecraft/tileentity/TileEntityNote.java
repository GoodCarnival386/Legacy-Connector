package legacyconnector.v1_12_2.net.minecraft.tileentity;

import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2's note block tile entity: the note (0-24) and playing it with the instrument of the block below (mods' note blocks extend it). */
public class TileEntityNote extends TileEntity implements org.kylebeep.legacyconnector.v1_12_2.bridge.TileViews1122.Refreshable, org.kylebeep.legacyconnector.core.flatten.ToldByTile.OfBlock {
    public byte note;
    public boolean previousRedstoneState;
    private boolean mcc$ofGame;
    /** The note read from the block: only another one is written, the block may have been tuned since. */
    private byte mcc$seen;

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setByte("note", note);
        compound.setBoolean("powered", previousRedstoneState);
        return compound;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        note = compound.getByte("note");
        note = (byte) Math.max(0, Math.min(24, note));
        previousRedstoneState = compound.getBoolean("powered");
        mcc$seen = -1;
        mcc$write();
    }

    @Override
    public void markDirty() {
        mcc$write();
        super.markDirty();
    }

    @Override
    public void mcc$from(net.minecraft.world.level.block.state.BlockState state) {
        if (state.hasProperty(net.minecraft.world.level.block.NoteBlock.NOTE)) note = state.getValue(net.minecraft.world.level.block.NoteBlock.NOTE).byteValue();
    }

    @Override
    public net.minecraft.world.level.block.state.BlockState mcc$told(net.minecraft.world.level.block.state.BlockState now) {
        return org.kylebeep.legacyconnector.core.flatten.ToldByTile.note(now, note);
    }

    /** The note goes into the game's note block this is the view of. */
    private void mcc$write() {
        var level = !mcc$ofGame || world == null || pos == null ? null : world.mcc$access();
        if (level == null || level.isClientSide() || note == mcc$seen) return;
        mcc$seen = note;
        var p = new net.minecraft.core.BlockPos(pos.getX(), pos.getY(), pos.getZ());
        var state = level.getBlockState(p);
        var then = org.kylebeep.legacyconnector.core.flatten.ToldByTile.note(state, note);
        if (then != state) level.setBlock(p, then, 3);
    }

    /** A view of a game note block (it keeps its note in the block state): the note is read from there. */
    @Override
    public void mcc$refresh() {
        // through the accessor: during generation that is the generation region (a worker must never read the real level)
        var level = world == null ? null : world.mcc$access();
        if (level == null || pos == null) return;
        var state = level.getBlockState(new net.minecraft.core.BlockPos(pos.getX(), pos.getY(), pos.getZ()));
        mcc$ofGame = state.getBlock() instanceof net.minecraft.world.level.block.NoteBlock;
        if (state.hasProperty(net.minecraft.world.level.block.NoteBlock.NOTE)) note = state.getValue(net.minecraft.world.level.block.NoteBlock.NOTE).byteValue();
        mcc$seen = note;
        if (state.hasProperty(net.minecraft.world.level.block.NoteBlock.POWERED)) previousRedstoneState = state.getValue(net.minecraft.world.level.block.NoteBlock.POWERED);
    }

    /** One note higher (24 wraps to 0), unless a mod's handler of the change says no or names another. */
    public void changePitch() {
        byte old = note;
        note = (byte) ((note + 1) % 25);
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
        float pitch = net.minecraft.world.level.block.NoteBlock.getPitchFromNote(note);
        level.playSound(null, p, instrument.getSoundEvent().value(), net.minecraft.sounds.SoundSource.RECORDS, 3.0F, pitch);
        if (level instanceof net.minecraft.server.level.ServerLevel server) {
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.NOTE, p.getX() + 0.5D, p.getY() + 1.2D, p.getZ() + 0.5D, 0, (double) note / 24.0D, 0.0D, 0.0D, 1.0D);
        }
    }
}
