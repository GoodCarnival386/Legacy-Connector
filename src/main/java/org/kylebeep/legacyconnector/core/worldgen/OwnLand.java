package org.kylebeep.legacyconnector.core.worldgen;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Which chunks of the Nether a mod's generator made. A mod that replaced the Nether's world provider makes only the chunks that did not exist yet, so the
 * game's own land, its fortresses and their mobs stand beside the mod's. The mark is saved with the chunk.
 */
public final class OwnLand {
    static Supplier<AttachmentType<Boolean>> type;

    private OwnLand() {}

    static void register(DeferredRegister<AttachmentType<?>> types) {
        type = types.register("own_land", OwnLand::newType);
    }

    static AttachmentType<Boolean> newType() {
        return AttachmentType.builder(() -> Boolean.FALSE).serialize(com.mojang.serialization.Codec.BOOL).build();
    }

    /** A mod's generator made the land of {@code chunk} in the old dimension {@code dimension}. */
    public static void made(ChunkAccess chunk, int dimension) {
        if (dimension == -1) chunk.setData(type, Boolean.TRUE);
    }

    /** Whether the game made the land at {@code pos} though a mod's generator has the level now; on the server's thread. No other dimension has both. */
    public static boolean isTheGames(ServerLevel level, BlockPos pos) {
        if (level.dimension() != Level.NETHER) return false;
        ChunkAccess chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        return chunk == null || !chunk.hasData(type);
    }
}
