package org.kylebeep.legacyconnector.v1_12_2.bridge;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122BlockEntity;
import org.slf4j.LoggerFactory;

/**
 * Tile entities a mod marked for removal. 1.12.2's {@code World.updateEntities} told each {@code onChunkUnload} and took it out of
 * {@code loadedTileEntityList} and {@code tickableTileEntities}, no more: it stayed in its chunk with all it held, was saved with the chunk and was
 * found by {@code getTileEntity}, it just did not tick any more. Put into the world again ({@code addTileEntity}, {@code setTileEntity}) it did.
 */
public final class StoppedTiles1122 {
    /** Weak and by identity; empty unless a mod marks one. */
    private static final Set<TileEntity> UNLISTED = Collections.newSetFromMap(new com.google.common.collect.MapMaker().weakKeys().makeMap());

    private StoppedTiles1122() {}

    public static void stop(TileEntity tile) {
        tile.mcc$untickable = true;
        UNLISTED.add(tile);
        BlockEntity host = tile.mcc$host;
        // a legacy host asks the tile entity before it ticks it; the game's own block entity is ticked by its chunk
        if (host != null && !(host instanceof Legacy1122BlockEntity) && inPlace(host)
                && host.getLevel().getChunkAt(host.getBlockPos()) instanceof org.kylebeep.legacyconnector.mixin.LevelChunkTickerAccess chunk)
            chunk.legacyconnector$removeBlockEntityTicker(host.getBlockPos());
        try {
            tile.onChunkUnload();
        } catch (RuntimeException | LinkageError e) {
            LoggerFactory.getLogger("LegacyConnector/Tiles").warn("Legacy tile entity {} failed in onChunkUnload: {}", tile.getClass().getName(), e.toString());
        }
    }

    /** The tile entity is put into the world (again). */
    public static void resume(TileEntity tile) {
        tile.mcc$untickable = false;
        if (UNLISTED.isEmpty() || !UNLISTED.remove(tile)) return;
        BlockEntity host = tile.mcc$host;
        if (host != null && !(host instanceof Legacy1122BlockEntity) && inPlace(host)) host.getLevel().getChunkAt(host.getBlockPos()).updateBlockEntityTicker(host);
    }

    /** The world's list without the marked ones. */
    public static List<TileEntity> listed(List<TileEntity> loaded) {
        if (!UNLISTED.isEmpty()) loaded.removeIf(UNLISTED::contains);
        return loaded;
    }

    private static boolean inPlace(BlockEntity host) {
        var level = host.getLevel();
        return level != null && !host.isRemoved() && level.isLoaded(host.getBlockPos()) && level.getBlockEntity(host.getBlockPos()) == host;
    }
}
