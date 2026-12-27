package org.kylebeep.legacyconnector.mixin.compat;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.kylebeep.legacyconnector.core.UnitWorlds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * PACK COMPAT (C2ME 0.3.0): with its experimental option {@code ioSystem.gcFreeChunkSerializer} (off by default, gone in 0.4.0) it writes a chunk's bytes itself and
 * hands them to the region file, past {@code ChunkStorage.write}. In a world with two versions of a mod the chunk then lacked the number of its era
 * ({@link UnitWorlds#stamp}), and at the next load the newer version's blocks in it were taken for the older one's. Both of its ways to save go through this method.
 */
@Pseudo
@Mixin(targets = "com.ishland.c2me.rewrites.chunk_serializer.common.ChunkDataSerializer", remap = false)
public abstract class C2meRawChunkUnitWorldsMixin {
    @Inject(method = "write", at = @At("TAIL"), require = 0)
    private static void legacyconnector$era(ServerLevel level, ChunkAccess chunk, @Coerce Object writer, CallbackInfo ci) {
        UnitWorlds.stampRaw(writer);
    }
}
