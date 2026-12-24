package legacyconnector.v1_12_2.net.minecraft.world.chunk.storage;

import java.io.DataInputStream;
import java.io.File;

/**
 * 1.12.2 region file (.mca, 32x32 chunks): reads through the modern region file of the same format. The chunk data it returns is
 * the modern chunk NBT. The files of the running world are written by the game alone (a second writer would corrupt the file the server keeps
 * open); a file elsewhere, such as the copy of a world a mod makes, can be written.
 */
public class RegionFile {
    private final File fileName;
    private net.minecraft.world.level.chunk.storage.RegionFile mcc$modern;

    public RegionFile(File fileNameIn) {
        this.fileName = fileNameIn;
        try {
            var info = new net.minecraft.world.level.chunk.storage.RegionStorageInfo("legacy", net.minecraft.world.level.Level.OVERWORLD, "chunk");
            this.mcc$modern = new net.minecraft.world.level.chunk.storage.RegionFile(info, fileNameIn.toPath(), fileNameIn.getParentFile().toPath(), false);
        } catch (java.io.IOException | RuntimeException e) {
            this.mcc$modern = null;
        }
    }

    /** Local chunk coordinates (0..31) inside the region. */
    public synchronized DataInputStream getChunkDataInputStream(int x, int z) {
        if (mcc$modern == null || x < 0 || x >= 32 || z < 0 || z >= 32) return null;
        try {
            return mcc$modern.getChunkDataInputStream(new net.minecraft.world.level.ChunkPos(x, z));
        } catch (java.io.IOException | RuntimeException e) {
            return null;
        }
    }

    /**
     * The stream whose bytes become the chunk's data when it is closed; null outside the region, as in 1.12.2. For a file of the running world the bytes
     * go nowhere, and the log says so once per file.
     */
    public synchronized java.io.DataOutputStream getChunkDataOutputStream(int x, int z) {
        if (x < 0 || x >= 32 || z < 0 || z >= 32) return null;
        try {
            if (mcc$modern != null && !mcc$gameOwns()) return mcc$modern.getChunkDataOutputStream(new net.minecraft.world.level.ChunkPos(x, z));
            mcc$warn("the game writes it itself", null);
        } catch (java.io.IOException | RuntimeException e) {
            mcc$warn("the file cannot be written", e);
        }
        return new java.io.DataOutputStream(java.io.OutputStream.nullOutputStream());
    }

    private boolean mcc$warned;

    private void mcc$warn(String why, Exception e) {
        if (mcc$warned) return;
        mcc$warned = true;
        org.slf4j.LoggerFactory.getLogger("LegacyConnector/World").warn("A mod's chunk data for {} is not saved: {}", fileName.getName(), why, e);
    }

    /** Whether the file is in the region folder of a dimension the running server has open. */
    private boolean mcc$gameOwns() {
        var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) return false;
        var root = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT);
        var folder = fileName.toPath().toAbsolutePath().normalize().getParent();
        for (var key : server.levelKeys()) {
            var region = net.minecraft.world.level.dimension.DimensionType.getStorageFolder(key, root).resolve("region");
            if (region.toAbsolutePath().normalize().equals(folder)) return true;
        }
        return false;
    }

    public boolean isChunkSaved(int x, int z) {
        return mcc$modern != null && x >= 0 && x < 32 && z >= 0 && z < 32 && mcc$modern.hasChunk(new net.minecraft.world.level.ChunkPos(x, z));
    }

    /** Whether the region holds data for the chunk (the 1.12 name of {@link #isChunkSaved}). */
    public boolean chunkExists(int x, int z) {
        return isChunkSaved(x, z);
    }

    public void close() throws java.io.IOException {
        if (mcc$modern != null) mcc$modern.close();
    }

    public File mcc$file() {
        return fileName;
    }
}
