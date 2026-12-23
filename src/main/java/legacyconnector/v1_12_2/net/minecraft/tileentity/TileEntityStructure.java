package legacyconnector.v1_12_2.net.minecraft.tileentity;

import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;

/** 1.12.2's structure block: its mode and structure name. A structure block of the game is seen through a view of these. */
public class TileEntityStructure extends TileEntity {
    /** Phantom fields: how the structure is mirrored and turned when it is placed. */
    @Deprecated
    private legacyconnector.v1_12_2.net.minecraft.util.Mirror mirror;
    @Deprecated
    private legacyconnector.v1_12_2.net.minecraft.util.Rotation rotation;
    private legacyconnector.v1_12_2.net.minecraft.util.Mirror mcc$mirror = legacyconnector.v1_12_2.net.minecraft.util.Mirror.NONE;
    private legacyconnector.v1_12_2.net.minecraft.util.Rotation mcc$rotation = legacyconnector.v1_12_2.net.minecraft.util.Rotation.NONE;
    private String name = "";
    private Mode mode = Mode.DATA;
    private final net.minecraft.world.level.block.entity.StructureBlockEntity mcc$structure;

    public TileEntityStructure() {
        this.mcc$structure = null;
    }

    /** A view of a game structure block. */
    public TileEntityStructure(net.minecraft.world.level.block.entity.StructureBlockEntity structure) {
        this.mcc$structure = structure;
    }

    /** The game's structure block this views, or null for a mod's own tile. */
    public net.minecraft.world.level.block.entity.StructureBlockEntity mcc$structureBlock() {
        return mcc$structure;
    }

    private legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos position = new legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos(0, 1, 0);
    private legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos size = new legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos(0, 0, 0);

    /** The structure's corner, relative to the block (default 0, 1, 0). */
    public legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos getPosition() {
        if (mcc$structure == null) return position;
        var p = mcc$structure.getStructurePos();
        return new legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos(p.getX(), p.getY(), p.getZ());
    }

    public void setPosition(legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos posIn) {
        position = posIn;
        if (mcc$structure != null && posIn != null) mcc$structure.setStructurePos(new net.minecraft.core.BlockPos(posIn.getX(), posIn.getY(), posIn.getZ()));
    }

    /** The structure's extent in blocks. */
    public legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos getStructureSize() {
        if (mcc$structure == null) return size;
        var s = mcc$structure.getStructureSize();
        return new legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos(s.getX(), s.getY(), s.getZ());
    }

    public void setSize(legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos sizeIn) {
        size = sizeIn;
        if (mcc$structure != null && sizeIn != null) mcc$structure.setStructureSize(new net.minecraft.core.Vec3i(sizeIn.getX(), sizeIn.getY(), sizeIn.getZ()));
    }

    public String getName() {
        return mcc$structure != null ? mcc$structure.getStructureName() : name;
    }

    public void setName(String nameIn) {
        name = nameIn == null ? "" : nameIn;
        if (mcc$structure != null) mcc$structure.setStructureName(name);
    }

    public static legacyconnector.v1_12_2.net.minecraft.util.Mirror mcc$get$mirror(TileEntityStructure te) {
        // the constants of the two versions have the same names
        return te.mcc$structure != null ? legacyconnector.v1_12_2.net.minecraft.util.Mirror.valueOf(te.mcc$structure.getMirror().name()) : te.mcc$mirror;
    }

    public static void mcc$set$mirror(TileEntityStructure te, legacyconnector.v1_12_2.net.minecraft.util.Mirror value) {
        te.mcc$mirror = value;
        if (te.mcc$structure != null && value != null) te.mcc$structure.setMirror(net.minecraft.world.level.block.Mirror.valueOf(value.name()));
    }

    public static legacyconnector.v1_12_2.net.minecraft.util.Rotation mcc$get$rotation(TileEntityStructure te) {
        return te.mcc$structure != null ? legacyconnector.v1_12_2.net.minecraft.util.Rotation.valueOf(te.mcc$structure.getRotation().name()) : te.mcc$rotation;
    }

    public static void mcc$set$rotation(TileEntityStructure te, legacyconnector.v1_12_2.net.minecraft.util.Rotation value) {
        te.mcc$rotation = value;
        if (te.mcc$structure != null && value != null) te.mcc$structure.setRotation(net.minecraft.world.level.block.Rotation.valueOf(value.name()));
    }

    public legacyconnector.v1_12_2.net.minecraft.util.Mirror getMirror() {
        return mcc$get$mirror(this);
    }

    public void setMirror(legacyconnector.v1_12_2.net.minecraft.util.Mirror mirrorIn) {
        mcc$set$mirror(this, mirrorIn);
    }

    public legacyconnector.v1_12_2.net.minecraft.util.Rotation getRotation() {
        return mcc$get$rotation(this);
    }

    public void setRotation(legacyconnector.v1_12_2.net.minecraft.util.Rotation rotationIn) {
        mcc$set$rotation(this, rotationIn);
    }

    public Mode getMode() {
        return mcc$structure != null ? Mode.valueOf(mcc$structure.getMode().name()) : mode;
    }

    public void setMode(Mode modeIn) {
        mode = modeIn;
        if (mcc$structure != null && modeIn != null) mcc$structure.setMode(net.minecraft.world.level.block.state.properties.StructureMode.valueOf(modeIn.name()));
    }

    private String author = "";
    private boolean powered;

    /** Opens the block's screen for an operator. A mod's own structure tile that does not override this has no screen here. */
    public boolean usedBy(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player) {
        return mcc$structure != null && player.mcc$entity instanceof net.minecraft.world.entity.player.Player p && mcc$structure.usedBy(p);
    }

    public void createdBy(legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase placer) {
        author = placer == null ? "" : placer.getName();
        if (mcc$structure != null && placer != null && placer.mcc$entity instanceof net.minecraft.world.entity.LivingEntity l) mcc$structure.createdBy(l);
    }

    public boolean isPowered() {
        return mcc$structure != null ? mcc$structure.isPowered() : powered;
    }

    public void setPowered(boolean poweredIn) {
        powered = poweredIn;
        if (mcc$structure != null) mcc$structure.setPowered(poweredIn);
    }

    public boolean save() {
        return save(true);
    }

    /** Saves the blocks in the corner's box; a mod's own tile that does not override this saves nothing. */
    public boolean save(boolean writeToDisk) {
        return mcc$structure != null && getMode() == Mode.SAVE && mcc$structure.saveStructure(writeToDisk);
    }

    public boolean load() {
        return load(true);
    }

    /** Places the named structure; a mod's own tile that does not override this places nothing. */
    public boolean load(boolean requireLoadedSize) {
        if (mcc$structure == null || getMode() != Mode.LOAD || !(mcc$structure.getLevel() instanceof net.minecraft.server.level.ServerLevel level)) return false;
        if (requireLoadedSize) return mcc$structure.placeStructureIfSameSize(level);
        mcc$structure.placeStructure(level);
        return true;
    }

    public void unloadStructure() {
        if (mcc$structure != null) mcc$structure.unloadStructure();
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setString("name", getName());
        compound.setString("mode", getMode().toString());
        compound.setString("author", author);
        compound.setString("rotation", getRotation().toString());
        compound.setString("mirror", getMirror().toString());
        compound.setBoolean("powered", isPowered());
        return compound;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        name = compound.getString("name");
        author = compound.getString("author");
        powered = compound.getBoolean("powered");
        try {
            mode = Mode.valueOf(compound.getString("mode"));
        } catch (IllegalArgumentException e) {
            mode = Mode.DATA;
        }
        try {
            setRotation(legacyconnector.v1_12_2.net.minecraft.util.Rotation.valueOf(compound.getString("rotation")));
        } catch (IllegalArgumentException e) {
            setRotation(legacyconnector.v1_12_2.net.minecraft.util.Rotation.NONE);
        }
        try {
            setMirror(legacyconnector.v1_12_2.net.minecraft.util.Mirror.valueOf(compound.getString("mirror")));
        } catch (IllegalArgumentException e) {
            setMirror(legacyconnector.v1_12_2.net.minecraft.util.Mirror.NONE);
        }
    }

    public enum Mode implements legacyconnector.v1_12_2.net.minecraft.util.IStringSerializable {
        SAVE("save", 0),
        LOAD("load", 1),
        CORNER("corner", 2),
        DATA("data", 3);

        private final String modeName;
        private final int modeId;

        Mode(String modeNameIn, int modeIdIn) {
            this.modeName = modeNameIn;
            this.modeId = modeIdIn;
        }

        public String getName() {
            return modeName;
        }

        public int getModeId() {
            return modeId;
        }

        public static Mode getById(int id) {
            return id >= 0 && id < values().length ? values()[id] : values()[0];
        }
    }
}
