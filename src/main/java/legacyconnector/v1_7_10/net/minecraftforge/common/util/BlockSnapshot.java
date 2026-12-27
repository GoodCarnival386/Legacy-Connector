package legacyconnector.v1_7_10.net.minecraftforge.common.util;

import legacyconnector.v1_7_10.cpw.mods.fml.common.registry.GameRegistry;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A block, its metadata and its tile entity's data at a position, taken before a change so the change can be undone. */
public class BlockSnapshot {
    public final int x;
    public final int y;
    public final int z;
    public final int dimId;
    public World world;
    /** Read it through {@link #getReplacedBlock}: a snapshot read from a file knows only the name until then. */
    public Block replacedBlock;
    public final GameRegistry.UniqueIdentifier blockIdentifier;
    public final int meta;
    public int flag = 3;
    /** The tile entity's saved data, or null when there was none. */
    public final NBTTagCompound nbt;

    public BlockSnapshot(World world, int x, int y, int z, Block block, int meta) {
        this(world, x, y, z, block, meta, mcc$tileData(world, x, y, z));
    }

    public BlockSnapshot(World world, int x, int y, int z, Block block, int meta, NBTTagCompound nbt) {
        this.world = world;
        var provider = world == null ? null : World.mcc$get$provider(world);
        this.dimId = provider == null ? 0 : provider.dimensionId;
        this.x = x;
        this.y = y;
        this.z = z;
        this.replacedBlock = block;
        this.blockIdentifier = block == null ? null : GameRegistry.findUniqueIdentifierFor(block);
        this.meta = meta;
        this.nbt = nbt;
    }

    public BlockSnapshot(World world, int x, int y, int z, Block block, int meta, int flag) {
        this(world, x, y, z, block, meta);
        this.flag = flag;
    }

    /** A block by its name, in a dimension that need not be loaded. */
    public BlockSnapshot(int dimension, int x, int y, int z, String modid, String blockName, int meta, int flag, NBTTagCompound nbt) {
        this.dimId = dimension;
        this.x = x;
        this.y = y;
        this.z = z;
        this.meta = meta;
        this.flag = flag;
        this.blockIdentifier = new GameRegistry.UniqueIdentifier(modid + ":" + blockName);
        this.nbt = nbt;
    }

    /** A snapshot saved with {@link #writeToNBT}. */
    public static BlockSnapshot readFromNBT(NBTTagCompound tag) {
        // Forge 1.7.10 tested "hasTE" the wrong way round and lost every saved tile entity; the data is read when it is there
        NBTTagCompound nbt = tag.getBoolean("hasTE") ? tag.getCompoundTag("tileEntity") : null;
        return new BlockSnapshot(tag.getInteger("dimension"), tag.getInteger("posX"), tag.getInteger("posY"), tag.getInteger("posZ"),
                tag.getString("blockMod"), tag.getString("blockName"), tag.getInteger("metadata"), tag.getInteger("flag"), nbt);
    }

    public void writeToNBT(NBTTagCompound compound) {
        compound.setString("blockMod", blockIdentifier == null ? "minecraft" : blockIdentifier.modId);
        compound.setString("blockName", blockIdentifier == null ? "air" : blockIdentifier.name);
        compound.setInteger("posX", x);
        compound.setInteger("posY", y);
        compound.setInteger("posZ", z);
        compound.setInteger("flag", flag);
        compound.setInteger("dimension", dimId);
        compound.setInteger("metadata", meta);
        compound.setBoolean("hasTE", nbt != null);
        if (nbt != null) compound.setTag("tileEntity", nbt);
    }

    public Block getReplacedBlock() {
        if (replacedBlock == null && blockIdentifier != null) replacedBlock = GameRegistry.findBlock(blockIdentifier.modId, blockIdentifier.name);
        return replacedBlock;
    }

    /** A new tile entity made of the saved data, null when the block had none. */
    public legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity getTileEntity() {
        return nbt == null ? null : legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity.createAndLoadEntity(nbt);
    }

    @Override
    public boolean equals(Object obj) {
        if (obj == null || getClass() != obj.getClass()) return false;
        BlockSnapshot other = (BlockSnapshot) obj;
        return x == other.x && y == other.y && z == other.z && meta == other.meta && dimId == other.dimId && java.util.Objects.equals(nbt, other.nbt)
                && java.util.Objects.equals(world, other.world) && java.util.Objects.equals(blockIdentifier, other.blockIdentifier);
    }

    @Override
    public int hashCode() {
        int hash = 7;
        hash = 73 * hash + x;
        hash = 73 * hash + y;
        hash = 73 * hash + z;
        hash = 73 * hash + meta;
        hash = 73 * hash + dimId;
        hash = 73 * hash + java.util.Objects.hashCode(nbt);
        hash = 73 * hash + java.util.Objects.hashCode(world);
        return 73 * hash + java.util.Objects.hashCode(blockIdentifier);
    }

    private static NBTTagCompound mcc$tileData(World world, int x, int y, int z) {
        if (world == null) return null;
        try {
            var te = world.getTileEntity(x, y, z);
            if (te == null) return null;
            NBTTagCompound tag = new NBTTagCompound();
            te.writeToNBT(tag);
            return tag;
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    public static BlockSnapshot getBlockSnapshot(World world, int x, int y, int z) {
        return new BlockSnapshot(world, x, y, z, world.getBlock(x, y, z), world.getBlockMetadata(x, y, z));
    }

    public static BlockSnapshot getBlockSnapshot(World world, int x, int y, int z, int flag) {
        return new BlockSnapshot(world, x, y, z, world.getBlock(x, y, z), world.getBlockMetadata(x, y, z), flag);
    }

    /** The block at the snapshot's position now. */
    public Block getCurrentBlock() {
        World current = getWorld();
        return current == null ? null : current.getBlock(x, y, z);
    }

    public World getWorld() {
        if (world == null) world = legacyconnector.v1_7_10.net.minecraftforge.common.DimensionManager.getWorld(dimId);
        return world;
    }

    public boolean restore() {
        return restore(false);
    }

    public boolean restore(boolean force) {
        return restore(force, true);
    }

    public boolean restore(boolean force, boolean applyPhysics) {
        return restoreToLocation(getWorld(), x, y, z, force, applyPhysics);
    }

    /**
     * Puts the snapshot back at a position: the block (only when {@code force} if another block stands at the snapshot's own position now, else
     * false), its metadata and its tile entity's data; {@code applyPhysics} notifies the neighbours. Forge read the metadata there at
     * {@code x & 15, z & 15}, another place in most chunks; it is read where the block is.
     */
    public boolean restoreToLocation(World world, int x, int y, int z, boolean force, boolean applyPhysics) {
        Block replaced = getReplacedBlock();
        if (world == null || replaced == null) return false;
        int flags = applyPhysics ? 3 : 2;
        if (!force && (getCurrentBlock() != replaced || world.getBlockMetadata(x, y, z) != meta)) return false;
        if (world.getBlock(x, y, z) != replaced || world.getBlockMetadata(x, y, z) != meta) {
            if (!world.setBlock(x, y, z, replaced, meta, flags)
                    && (world.getBlock(x, y, z) != replaced || world.getBlockMetadata(x, y, z) != meta)) return false;
        }
        world.markBlockForUpdate(x, y, z);
        if (nbt != null) {
            var te = world.getTileEntity(x, y, z);
            if (te != null) {
                var data = (NBTTagCompound) nbt.copy();
                data.setInteger("x", x);
                data.setInteger("y", y);
                data.setInteger("z", z);
                te.readFromNBT(data);
                te.markDirty();
            }
        }
        return true;
    }
}
