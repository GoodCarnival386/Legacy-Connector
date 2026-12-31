package legacyconnector.v1_12_2.net.minecraft.tileentity;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2's note block tile entity: the note (0-24) and playing it with the instrument of the block below (mods' note blocks extend it). */
public class TileEntityNote extends TileEntity implements org.kylebeep.legacyconnector.v1_12_2.bridge.TileViews1122.Refreshable {
    /** Phantom: redirected to {@link #mcc$get$note}/{@link #mcc$set$note}. */
    @Deprecated
    public byte note;
    /** Phantom: redirected to {@link #mcc$get$previousRedstoneState}/{@link #mcc$set$previousRedstoneState}. */
    @Deprecated
    public boolean previousRedstoneState;
    private byte mcc$note;
    private boolean mcc$powered;
    /** Handed out for a note block of the game, which keeps both in its state. */
    private boolean mcc$ofBlock;

    public static byte mcc$get$note(TileEntityNote e) {
        return e.mcc$ofBlock && e.world != null ? org.kylebeep.legacyconnector.core.NoteState.note(e.world.mcc$access(), mcc$at(e), e.mcc$note) : e.mcc$note;
    }

    public static void mcc$set$note(TileEntityNote e, byte value) {
        e.mcc$note = value;
        if (e.mcc$ofBlock && e.world != null) org.kylebeep.legacyconnector.core.NoteState.setNote(e.world.mcc$access(), mcc$at(e), value);
    }

    public static boolean mcc$get$previousRedstoneState(TileEntityNote e) {
        return e.mcc$ofBlock && e.world != null ? org.kylebeep.legacyconnector.core.NoteState.powered(e.world.mcc$access(), mcc$at(e), e.mcc$powered) : e.mcc$powered;
    }

    public static void mcc$set$previousRedstoneState(TileEntityNote e, boolean value) {
        e.mcc$powered = value;
        if (e.mcc$ofBlock && e.world != null) org.kylebeep.legacyconnector.core.NoteState.setPowered(e.world.mcc$access(), mcc$at(e), value);
    }

    private static net.minecraft.core.BlockPos mcc$at(TileEntityNote e) {
        return e.pos == null ? null : new net.minecraft.core.BlockPos(e.pos.getX(), e.pos.getY(), e.pos.getZ());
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
        var state = level.getBlockState(new net.minecraft.core.BlockPos(pos.getX(), pos.getY(), pos.getZ()));
        mcc$ofBlock = state.hasProperty(net.minecraft.world.level.block.NoteBlock.NOTE);
        if (!mcc$ofBlock) return;
        mcc$note = state.getValue(net.minecraft.world.level.block.NoteBlock.NOTE).byteValue();
        mcc$powered = state.getValue(net.minecraft.world.level.block.NoteBlock.POWERED);
    }

    /** One note higher (24 wraps to 0), unless a mod's handler of the change says no or names another. */
    public void changePitch() {
        byte old = mcc$get$note(this);
        mcc$set$note(this, (byte) ((old + 1) % 25));
        if (!legacyconnector.v1_12_2.net.minecraftforge.common.ForgeHooks.onNoteChange(this, old)) return;
        markDirty();
    }

    /**
     * Sends the note block's event when the block above is air, the instrument by the block below. The event is the game's note block's: the server
     * gives it to no other block, so a mod's own note block stays silent here, as in 1.12.2.
     */
    public void triggerNote(World worldIn, BlockPos posIn) {
        if (worldIn == null || worldIn.getBlockState(posIn.up()).getMaterial() != Material.AIR) return;
        IBlockState below = worldIn.getBlockState(posIn.down());
        Material material = below.getMaterial();
        Block block = below.getBlock();
        int instrument = 0;
        if (material == Material.ROCK) instrument = 1;
        if (material == Material.SAND) instrument = 2;
        if (material == Material.GLASS) instrument = 3;
        if (material == Material.WOOD) instrument = 4;
        if (block == Blocks.CLAY) instrument = 5;
        if (block == Blocks.GOLD_BLOCK) instrument = 6;
        if (block == Blocks.WOOL) instrument = 7;
        if (block == Blocks.PACKED_ICE) instrument = 8;
        if (block == Blocks.BONE_BLOCK) instrument = 9;
        mcc$tune(worldIn, posIn);
        worldIn.addBlockEvent(posIn, Blocks.NOTEBLOCK, instrument, mcc$get$note(this));
    }

    /** The modern note block plays the note of its state, not the event's: a note a mod set here goes into the state first. */
    private void mcc$tune(World worldIn, BlockPos posIn) {
        var level = worldIn.mcc$liveLevel();
        byte note = mcc$get$note(this);
        if (level == null || note < 0 || note > 24) return;
        var p = new net.minecraft.core.BlockPos(posIn.getX(), posIn.getY(), posIn.getZ());
        var state = level.getBlockState(p);
        if (state.getBlock() instanceof net.minecraft.world.level.block.NoteBlock && state.getValue(net.minecraft.world.level.block.NoteBlock.NOTE) != note) {
            level.setBlock(p, state.setValue(net.minecraft.world.level.block.NoteBlock.NOTE, (int) note), 2 | 16); // the look only, no updates
        }
    }
}
