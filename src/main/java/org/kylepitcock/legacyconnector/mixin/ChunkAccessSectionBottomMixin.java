package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.kylepitcock.legacyconnector.core.SectionBottoms;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Each section of a chunk learns its bottom block y when the chunk is made ({@link SectionBottoms}: legacy {@code bottomBlockY()}). */
@Mixin(ChunkAccess.class)
public abstract class ChunkAccessSectionBottomMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void legacyconnector$sectionBottoms(CallbackInfo ci) {
        ChunkAccess self = (ChunkAccess) (Object) this;
        // an ImposterProtoChunk answers the sections of the LevelChunk it wraps, which is set only after this constructor (and whose
        // sections already learnt their bottoms when it was made): reading them here threw for every chunk reaching full status
        if (self instanceof net.minecraft.world.level.chunk.ImposterProtoChunk) return;
        LevelChunkSection[] sections = self.getSections();
        for (int i = 0; i < sections.length; i++) {
            SectionBottoms.set(sections[i], SectionPos.sectionToBlockCoord(self.getSectionYFromSectionIndex(i)));
        }
    }
}
