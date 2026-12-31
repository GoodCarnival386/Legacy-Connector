package legacyconnector.v1_7_10.net.minecraft.tileentity;

import com.mojang.authlib.GameProfile;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;

/**
 * A mob head on the ground or a wall: type 0 skeleton, 1 wither skeleton, 2 zombie, 3 player (with the player's profile),
 * 4 creeper; the rotation (0-15) is set for heads standing on the ground. Saved as 1.7.10 did ("SkullType", "Rot", "Owner").
 */
public class TileEntitySkull extends TileEntity {
    private int skullType;
    private int skullRotation;
    private GameProfile field_152110_j;
    /** The placed head this views; null for a tile entity of a mod's own. */
    private net.minecraft.world.level.block.entity.SkullBlockEntity mcc$head;

    /**
     * Reads a modern head block entity into this view: the head type from its block (the 1.7.10 type numbers), the rotation of a floor
     * head and the owner profile of a player head. Witchery's vampire ritual finds its skeleton skull through {@code getSkullType}.
     */
    public void mcc$sync(net.minecraft.world.level.block.entity.SkullBlockEntity be) {
        mcc$head = be;
        var state = be.getBlockState();
        if (mcc$number(state) >= 0) skullType = mcc$number(state);
        if (state.hasProperty(net.minecraft.world.level.block.SkullBlock.ROTATION)) skullRotation = state.getValue(net.minecraft.world.level.block.SkullBlock.ROTATION);
        var owner = be.getOwnerProfile();
        field_152110_j = skullType == 3 && owner != null ? owner.gameProfile() : null;
    }

    /** The number 1.7.10 had for the kind, or -1. */
    private static int mcc$number(net.minecraft.world.level.block.state.BlockState state) {
        int kind = org.kylebeep.legacyconnector.core.PlacedHead.kindOf(state);
        return kind <= 4 ? kind : -1;
    }

    /** Shows what this holds in the world; the kind only when it was set: this has no number for a head of a later version. */
    private void mcc$apply(boolean kind) {
        if (mcc$head == null) return;
        var state = mcc$head.getBlockState();
        if (kind && skullType <= 4) state = org.kylebeep.legacyconnector.core.PlacedHead.ofKind(state, skullType);
        state = org.kylebeep.legacyconnector.core.PlacedHead.turned(state, skullRotation);
        var now = org.kylebeep.legacyconnector.core.PlacedHead.put(worldObj == null ? null : worldObj.mcc$level(), mcc$head, state);
        if (now != mcc$head) {
            mcc$head = now;
            org.kylebeep.legacyconnector.v1_7_10.bridge.TileEntityBridge.adopt(now, this);
        }
        if (kind && skullType == 3) org.kylebeep.legacyconnector.core.PlacedHead.owner(mcc$head, field_152110_j);
    }

    /** {@code func_152107_a}: sets the head type (and forgets the player profile). */
    public void func_152107_a(int type) {
        this.skullType = type;
        this.field_152110_j = null;
        mcc$apply(true);
    }

    /** {@code func_152106_a}: makes this a player head with that profile. */
    public void func_152106_a(GameProfile profile) {
        this.skullType = 3;
        this.field_152110_j = profile;
        mcc$apply(true);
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
        mcc$apply(false);
    }

    /** 1.7.2: head type and player name. */
    public void func_145905_a(int type, String owner) {
        this.skullType = type;
        this.field_152110_j = owner == null || owner.isEmpty() ? null : mcc$named(owner);
        mcc$apply(true);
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
            legacyconnector.v1_7_10.net.minecraft.nbt.NBTUtil.writeGameProfileToNBT(owner, field_152110_j);
            tag.setTag("Owner", owner);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        int shown = skullType;
        skullType = tag.getByte("SkullType");
        skullRotation = tag.getByte("Rot");
        if (skullType == 3) {
            if (tag.hasKey("Owner", 10)) {
                field_152110_j = legacyconnector.v1_7_10.net.minecraft.nbt.NBTUtil.readGameProfileFromNBT(tag.getCompoundTag("Owner"));
            } else if (tag.hasKey("ExtraType", 8) && !tag.getString("ExtraType").isEmpty()) {
                field_152110_j = mcc$named(tag.getString("ExtraType"));
            }
        }
        // a dragon's or a piglin's head was written with the kind this had for want of a number: read back, it is the same head
        if (tag.hasKey("SkullType")) mcc$apply(skullType != shown || mcc$head == null || mcc$number(mcc$head.getBlockState()) >= 0);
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
