package org.kylebeep.legacyconnector.v1_18_2.world.structure;

import com.mojang.serialization.Codec;
import java.util.Optional;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces;

/**
 * Minecraft 1.18's {@code OceanMonumentFeature}: a mod extends it to place an ocean monument of its own (The Lost Cities' subclass). The pieces are
 * the game's own monument, placed as 1.18.2 placed it: over the chunk's centre, on the ocean floor's side of the world.
 */
public class OceanMonumentFeature1182 extends StructureFeature1182<NoneFeatureConfiguration> {
    public OceanMonumentFeature1182(Codec<NoneFeatureConfiguration> codec) {
        super(codec, PieceGeneratorSupplier1182.simple(PieceGeneratorSupplier1182.checkForBiomeOnTop(Heightmap.Types.OCEAN_FLOOR_WG), (builder, context) -> {
            ChunkPos chunk = context.chunkPos();
            builder.addPiece(new OceanMonumentPieces.MonumentBuilding(context.random(), chunk.getMinBlockX() - 29, chunk.getMinBlockZ() - 29,
                    Direction.Plane.HORIZONTAL.getRandomDirection(context.random())));
        }));
    }
}
