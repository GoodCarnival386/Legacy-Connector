package org.kylepitcock.legacyconnector.mixin;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Replaces a level's structure sets before its positions are generated (StructureSpacing1165: a 1.16 dimension's own grids). */
@Mixin(ChunkGeneratorStructureState.class)
public interface ChunkGeneratorStructureStateAccess {
    @Mutable
    @Accessor("possibleStructureSets")
    void legacyconnector$setPossibleStructureSets(List<Holder<StructureSet>> sets);
}
