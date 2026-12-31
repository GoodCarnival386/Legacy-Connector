package legacyconnector.v1_7_10.net.minecraft.tileentity;

import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/**
 * A note block's pitch (0-24) and last redstone state. The modern note block keeps its note in the block state, so for a
 * vanilla note block this is a view: its fields are the block's state ({@link org.kylebeep.legacyconnector.core.NoteState}).
 */
public class TileEntityNote extends TileEntity implements org.kylebeep.legacyconnector.core.flatten.ToldByTile.OfBlock {
    /** Phantom: redirected to {@link #mcc$get$note}/{@link #mcc$set$note}. */
    @Deprecated
    public byte note;
    /** Phantom: redirected to {@link #mcc$get$previousRedstoneState}/{@link #mcc$set$previousRedstoneState}. */
    @Deprecated
    public boolean previousRedstoneState;
    private byte mcc$note;
    private boolean mcc$powered;
    /** The modern note block this views; null for a standalone tile entity. */
    private final org.kylebeep.legacyconnector.core.worldgen.RegionRef mcc$level;
    private final net.minecraft.core.BlockPos mcc$pos;

    public TileEntityNote() {
        this.mcc$level = null;
        this.mcc$pos = null;
    }

    /** View of the vanilla note block at a position. */
    public TileEntityNote(net.minecraft.world.level.LevelAccessor level, net.minecraft.core.BlockPos pos) {
        this.mcc$level = new org.kylebeep.legacyconnector.core.worldgen.RegionRef(level);
        this.mcc$pos = pos.immutable();
        mcc$note = mcc$get$note(this);
        mcc$powered = mcc$get$previousRedstoneState(this);
    }

    /** Where the block is read and written now. A tile entity a generator kept outlives its region, which refuses every read then: its world knows (as for 1.12.2's). */
    private net.minecraft.world.level.LevelAccessor mcc$at() {
        return mcc$level.isRegion() && worldObj != null ? worldObj.mcc$level() : mcc$level.get();
    }

    public static byte mcc$get$note(TileEntityNote e) {
        return e.mcc$level != null ? org.kylebeep.legacyconnector.core.NoteState.note(e.mcc$at(), e.mcc$pos, e.mcc$note) : e.mcc$note;
    }

    public static void mcc$set$note(TileEntityNote e, byte value) {
        e.mcc$note = value;
        if (e.mcc$level != null) org.kylebeep.legacyconnector.core.NoteState.setNote(e.mcc$at(), e.mcc$pos, value);
    }

    public static boolean mcc$get$previousRedstoneState(TileEntityNote e) {
        return e.mcc$level != null ? org.kylebeep.legacyconnector.core.NoteState.powered(e.mcc$at(), e.mcc$pos, e.mcc$powered) : e.mcc$powered;
    }

    public static void mcc$set$previousRedstoneState(TileEntityNote e, boolean value) {
        e.mcc$powered = value;
        if (e.mcc$level != null) org.kylebeep.legacyconnector.core.NoteState.setPowered(e.mcc$at(), e.mcc$pos, value);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setByte("note", mcc$get$note(this));
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        mcc$set$note(this, (byte) Math.max(0, Math.min(24, tag.getByte("note"))));
    }

    @Override
    public void mcc$from(net.minecraft.world.level.block.state.BlockState state) {
        if (state.hasProperty(net.minecraft.world.level.block.NoteBlock.NOTE)) mcc$note = state.getValue(net.minecraft.world.level.block.NoteBlock.NOTE).byteValue();
    }

    @Override
    public net.minecraft.world.level.block.state.BlockState mcc$told(net.minecraft.world.level.block.state.BlockState now) {
        return org.kylebeep.legacyconnector.core.flatten.ToldByTile.note(now, mcc$get$note(this));
    }

    /** One step up in pitch (wrapping after 24). */
    public void changePitch() {
        byte old = mcc$get$note(this);
        mcc$set$note(this, (byte) ((old + 1) % 25));
        // Forge: a mod may keep the old note or name another
        if (getWorldObj() != null && !legacyconnector.v1_7_10.net.minecraftforge.common.ForgeHooks.onNoteChange(this, old)) return;
        markDirty();
    }

    /** Plays the note when the block above is air (the instrument comes from the block below). */
    public void triggerNote(World world, int x, int y, int z) {
        if (world.getBlock(x, y + 1, z).getMaterial() != Material.air) return;
        if (mcc$level != null) {
            if (mcc$at() instanceof net.minecraft.world.level.Level live) live.blockEvent(mcc$pos, live.getBlockState(mcc$pos).getBlock(), 0, 0);
            return;
        }
        Material below = world.getBlock(x, y - 1, z).getMaterial();
        int instrument = 0;
        if (below == Material.rock) instrument = 1;
        if (below == Material.sand) instrument = 2;
        if (below == Material.glass) instrument = 3;
        if (below == Material.wood) instrument = 4;
        world.addBlockEvent(x, y, z, Blocks.noteblock, instrument, mcc$get$note(this));
    }
}
