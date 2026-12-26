package org.kylebeep.legacyconnector.core.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

/**
 * Where structures stand whose starts are recorded as a legacy generator builds them ({@link LegacyGeneratorStructure}): any chunk may hold one, so
 * {@code /locate structure} looks at every chunk, but the game starts none itself. Saying so here spares each new chunk a random and a
 * generation context for every such structure; a mod can have hundreds.
 */
public final class RecordedPlacement extends RandomSpreadStructurePlacement {
    public static final MapCodec<RecordedPlacement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.INT.fieldOf("salt").forGetter(p -> p.salt())).apply(i, RecordedPlacement::new));

    /** Set when the placement type is registered (LegacyConnector). */
    public static StructurePlacementType<RecordedPlacement> TYPE;

    public RecordedPlacement(int salt) {
        // spacing 1; /locate names the middle of the start's chunk
        super(new Vec3i(8, 0, 8), FrequencyReductionMethod.DEFAULT, 1, salt, Optional.empty(), 1, 0, RandomSpreadType.LINEAR);
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
        return false;
    }

    @Override
    public StructurePlacementType<?> type() {
        return TYPE;
    }
}
