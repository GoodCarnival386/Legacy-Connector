package legacyconnector.v1_7_10.net.minecraft.tileentity;

import com.mojang.authlib.GameProfile;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;

/**
 * A mob head on the ground or a wall: type 0 skeleton, 1 wither skeleton, 2 zombie, 3 player (with the player's profile),
 * 4 creeper; the rotation (0-15) is set for heads standing on the ground. Saved as 1.7.10 did ("SkullType", "Rot", "Owner").
 */
public class TileEntitySkull extends TileEntity implements org.kylebeep.legacyconnector.core.flatten.ToldByTile.OfBlock {
    private int skullType;
    private int skullRotation;
    private GameProfile field_152110_j;
    /** The game's head this is the view of, or null. */
    private net.minecraft.world.level.block.entity.SkullBlockEntity mcc$skull;

    @Override
    public void mcc$from(net.minecraft.world.level.block.state.BlockState state) {
        skullType = Math.max(0, org.kylebeep.legacyconnector.core.flatten.ToldByTile.headKind(state));
        if (state.hasProperty(net.minecraft.world.level.block.SkullBlock.ROTATION)) skullRotation = state.getValue(net.minecraft.world.level.block.SkullBlock.ROTATION);
    }

    @Override
    public net.minecraft.world.level.block.state.BlockState mcc$told(net.minecraft.world.level.block.state.BlockState now) {
        return org.kylebeep.legacyconnector.core.flatten.ToldByTile.head(now, skullType, skullRotation);
    }

    /** What this head is goes into the game's one: its kind is a block of its own today. */
    private void mcc$write() {
        if (mcc$skull == null) return;
        var now = org.kylebeep.legacyconnector.core.flatten.ToldByTile.head(worldObj == null ? null : worldObj.mcc$level(), mcc$skull, skullType, skullRotation, field_152110_j);
        if (now == mcc$skull) return;
        mcc$skull = now;
        mcc$host = now;
        org.kylebeep.legacyconnector.v1_7_10.bridge.TileEntityBridge.adopt(now, this);
    }

    /**
     * Reads a modern head block entity into this view: the head type from its block (the 1.7.10 type numbers), the rotation of a floor
     * head and the owner profile of a player head. Witchery's vampire ritual finds its skeleton skull through {@code getSkullType}.
     */
    public void mcc$sync(net.minecraft.world.level.block.entity.SkullBlockEntity be) {
        mcc$skull = be;
        var state = be.getBlockState();
        if (state.getBlock() instanceof net.minecraft.world.level.block.AbstractSkullBlock skull) {
            var type = skull.getType();
            if (type == net.minecraft.world.level.block.SkullBlock.Types.SKELETON) skullType = 0;
            else if (type == net.minecraft.world.level.block.SkullBlock.Types.WITHER_SKELETON) skullType = 1;
            else if (type == net.minecraft.world.level.block.SkullBlock.Types.ZOMBIE) skullType = 2;
            else if (type == net.minecraft.world.level.block.SkullBlock.Types.PLAYER) skullType = 3;
            else if (type == net.minecraft.world.level.block.SkullBlock.Types.CREEPER) skullType = 4;
        }
        if (state.hasProperty(net.minecraft.world.level.block.SkullBlock.ROTATION)) skullRotation = state.getValue(net.minecraft.world.level.block.SkullBlock.ROTATION);
        var owner = be.getOwnerProfile();
        field_152110_j = skullType == 3 && owner != null ? owner.gameProfile() : null;
    }

    /** {@code func_152107_a}: sets the head type (and forgets the player profile). */
    public void func_152107_a(int type) {
        this.skullType = type;
        this.field_152110_j = null;
        mcc$write();
    }

    /** {@code func_152106_a}: makes this a player head with that profile. */
    public void func_152106_a(GameProfile profile) {
        this.skullType = 3;
        this.field_152110_j = profile;
        mcc$write();
        markDirty();
    }

    /** The player profile of a player head, or null. */
    public GameProfile func_152108_a() {
        return field_152110_j;
    }

    public int getSkullType() {
        return skullType;
    }

    public int getSkullRotation() {
        return skullRotation;
    }

    public void setSkullRotation(int rotation) {
        this.skullRotation = rotation;
        mcc$write();
    }

    /** 1.7.2: head type and player name. */
    public void func_145905_a(int type, String owner) {
        this.skullType = type;
        this.field_152110_j = owner == null || owner.isEmpty() ? null : mcc$named(owner);
        mcc$write();
    }

    public int func_145906_b() {
        return getSkullRotation();
    }

    public void func_145903_a(int rotation) {
        setSkullRotation(rotation);
    }

    public String func_145907_c() {
        return field_152110_j == null || field_152110_j.getName() == null ? "" : field_152110_j.getName();
    }

    /** A profile known only by its name (the modern profile needs an id: the nil one). */
    private static GameProfile mcc$named(String name) {
        return new GameProfile(net.minecraft.Util.NIL_UUID, name);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setByte("SkullType", (byte) (skullType & 255));
        tag.setByte("Rot", (byte) (skullRotation & 255));
        if (field_152110_j != null) {
            NBTTagCompound owner = new NBTTagCompound();
            if (field_152110_j.getName() != null && !field_152110_j.getName().isEmpty()) owner.setString("Name", field_152110_j.getName());
            if (field_152110_j.getId() != null && !net.minecraft.Util.NIL_UUID.equals(field_152110_j.getId())) owner.setString("Id", field_152110_j.getId().toString());
            tag.setTag("Owner", owner);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        skullType = tag.getByte("SkullType");
        skullRotation = tag.getByte("Rot");
        if (skullType == 3) {
            if (tag.hasKey("Owner", 10)) {
                NBTTagCompound owner = tag.getCompoundTag("Owner");
                String name = owner.getString("Name");
                java.util.UUID id = net.minecraft.Util.NIL_UUID;
                try {
                    if (owner.hasKey("Id", 8)) id = java.util.UUID.fromString(owner.getString("Id"));
                } catch (IllegalArgumentException ignored) {
                    // not a uuid: the profile is known by name only
                }
                field_152110_j = name.isEmpty() && id.equals(net.minecraft.Util.NIL_UUID) ? null : new GameProfile(id, name);
            } else if (tag.hasKey("ExtraType", 8) && !tag.getString("ExtraType").isEmpty()) {
                field_152110_j = mcc$named(tag.getString("ExtraType"));
            }
        }
        mcc$write();
    }

    /** The clients are told what it holds. */
    @Override
    public legacyconnector.v1_7_10.net.minecraft.network.Packet getDescriptionPacket() {
        return mcc$savedAs(4);
    }

    @Override
    public boolean mcc$loadsPacket(int type) {
        return type == 4;
    }
}
