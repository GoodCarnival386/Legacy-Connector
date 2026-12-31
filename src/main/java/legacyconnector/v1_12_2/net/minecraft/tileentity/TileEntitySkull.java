package legacyconnector.v1_12_2.net.minecraft.tileentity;

import com.mojang.authlib.GameProfile;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.util.ITickable;

/**
 * 1.12.2's mob head: its kind (0 skeleton, 1 wither skeleton, 2 zombie, 3 player, 4 creeper, 5 dragon), its 16-step rotation on the
 * floor and the player profile of a player head (completed with its skin from the session service). A head of the game is seen
 * through a view of the modern head.
 */
public class TileEntitySkull extends TileEntity implements ITickable, org.kylebeep.legacyconnector.v1_12_2.bridge.TileViews1122.Refreshable {
    private int skullType;
    private int skullRotation;
    private GameProfile playerProfile;
    private int dragonAnimatedTicks;
    private boolean dragonAnimated;
    private static com.mojang.authlib.minecraft.MinecraftSessionService sessionService;
    /** The server's profile cache as set by the server (the game's own cache answers lookups). */
    private static legacyconnector.v1_12_2.net.minecraft.server.management.PlayerProfileCache profileCache;
    private net.minecraft.world.level.block.entity.SkullBlockEntity mcc$skull;

    public TileEntitySkull() {
        this.mcc$skull = null;
    }

    /** A view of a game head. */
    public TileEntitySkull(net.minecraft.world.level.block.entity.SkullBlockEntity skull) {
        this.mcc$skull = skull;
        mcc$refresh();
    }

    @Override
    public void mcc$refresh() {
        if (mcc$skull == null) return;
        var state = mcc$skull.getBlockState();
        int kind = org.kylebeep.legacyconnector.core.PlacedHead.kindOf(state);
        if (kind >= 0) skullType = kind;
        if (state.hasProperty(net.minecraft.world.level.block.SkullBlock.ROTATION)) skullRotation = state.getValue(net.minecraft.world.level.block.SkullBlock.ROTATION);
        var owner = mcc$skull.getOwnerProfile();
        playerProfile = owner == null ? null : owner.gameProfile();
    }

    /** Shows what this holds in the world; the kind only when it was set: this has no number for a head of a later version. */
    private void mcc$apply(boolean kind) {
        if (mcc$skull == null) return;
        var state = mcc$skull.getBlockState();
        if (kind) state = org.kylebeep.legacyconnector.core.PlacedHead.ofKind(state, skullType);
        state = org.kylebeep.legacyconnector.core.PlacedHead.turned(state, skullRotation);
        var now = org.kylebeep.legacyconnector.core.PlacedHead.put(world == null ? null : world.mcc$access(), mcc$skull, state);
        if (now != mcc$skull) {
            mcc$skull = now;
            org.kylebeep.legacyconnector.v1_12_2.bridge.TileViews1122.moved(now, this);
        }
        if (kind && skullType == 3) org.kylebeep.legacyconnector.core.PlacedHead.owner(mcc$skull, playerProfile);
    }

    public static void setSessionService(com.mojang.authlib.minecraft.MinecraftSessionService sessionServiceIn) {
        sessionService = sessionServiceIn;
    }

    /** Server-wide profile cache (the modern server keeps its own). */
    public static void setProfileCache(legacyconnector.v1_12_2.net.minecraft.server.management.PlayerProfileCache profileCacheIn) {
        profileCache = profileCacheIn;
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setByte("SkullType", (byte) (skullType & 255));
        compound.setByte("Rot", (byte) (skullRotation & 255));
        if (playerProfile != null) {
            NBTTagCompound owner = legacyconnector.v1_12_2.net.minecraft.nbt.NBTUtil.writeGameProfile(new NBTTagCompound(), playerProfile);
            if (net.minecraft.Util.NIL_UUID.equals(playerProfile.getId())) owner.removeTag("Id"); // known by name only
            compound.setTag("Owner", owner);
        }
        return compound;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        int shown = skullType;
        skullType = compound.getByte("SkullType");
        skullRotation = compound.getByte("Rot");
        if (skullType == 3 && compound.hasKey("Owner", 10)) {
            playerProfile = mcc$owner(compound.getCompoundTag("Owner"));
        } else if (skullType == 3 && compound.hasKey("ExtraType", 8)) {
            String s = compound.getString("ExtraType");
            if (!s.isEmpty()) {
                playerProfile = new GameProfile(net.minecraft.Util.NIL_UUID, s);
                updatePlayerProfile();
            }
        }
        // a piglin's head was written with the kind this had for want of a number: read back, it is the same head
        if (compound.hasKey("SkullType")) mcc$apply(skullType != shown || mcc$skull == null || org.kylebeep.legacyconnector.core.PlacedHead.kindOf(mcc$skull.getBlockState()) >= 0);
    }

    /** The saved profile; one saved by name only has no id, and not the one an offline player of that name has: it is looked up by the name. */
    private static GameProfile mcc$owner(NBTTagCompound owner) {
        GameProfile read = legacyconnector.v1_12_2.net.minecraft.nbt.NBTUtil.readGameProfileFromNBT(owner);
        if (read == null || owner.hasKey("Id", 8)) return read;
        GameProfile named = new GameProfile(net.minecraft.Util.NIL_UUID, read.getName());
        named.getProperties().putAll(read.getProperties());
        return named;
    }

    /** The dragon head's jaw moves while it is powered. */
    @Override
    public void update() {
        if (skullType == 5 && world != null) {
            if (world.isBlockPowered(pos)) {
                dragonAnimated = true;
                ++dragonAnimatedTicks;
            } else {
                dragonAnimated = false;
            }
        }
    }

    public float getAnimationProgress(float partialTicks) {
        return dragonAnimated ? (float) dragonAnimatedTicks + partialTicks : (float) dragonAnimatedTicks;
    }

    public GameProfile getPlayerProfile() {
        return playerProfile;
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        return writeToNBT(new NBTTagCompound());
    }

    public void setType(int type) {
        this.skullType = type;
        this.playerProfile = null;
        mcc$apply(true);
    }

    public void setPlayerProfile(GameProfile playerProfile) {
        this.skullType = 3;
        this.playerProfile = playerProfile;
        updatePlayerProfile();
        mcc$apply(true);
    }

    private void updatePlayerProfile() {
        playerProfile = updateGameProfile(playerProfile);
        markDirty();
    }

    /** A player profile with its skin; never blocks: a skin that is still looked up is added to the returned profile when it arrives. */
    public static GameProfile updateGameProfile(GameProfile input) {
        return org.kylebeep.legacyconnector.core.FilledProfiles.of(input);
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

    @Override
    public void mirror(legacyconnector.v1_12_2.net.minecraft.util.Mirror mirrorIn) {
        if (world != null && world.getBlockState(pos).getValue(legacyconnector.v1_12_2.net.minecraft.block.BlockDirectional.FACING) == legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.UP) {
            setSkullRotation(mirrorIn.mirrorRotation(skullRotation, 16));
        }
    }

    @Override
    public void rotate(legacyconnector.v1_12_2.net.minecraft.util.Rotation rotationIn) {
        if (world != null && world.getBlockState(pos).getValue(legacyconnector.v1_12_2.net.minecraft.block.BlockDirectional.FACING) == legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.UP) {
            setSkullRotation(rotationIn.rotate(skullRotation, 16));
        }
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketUpdateTileEntity getUpdatePacket() {
        return new legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketUpdateTileEntity(pos, 4, getUpdateTag());
    }

    @Override
    public boolean mcc$loadsPacket(int type) {
        return type == 4;
    }
}
