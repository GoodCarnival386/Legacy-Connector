package shukaro.artifice.world;

import java.util.Set;

/** Test fixture: the shape of the mod's own interface, for ArtificeClusterQueue1710Test. */
public interface ISuspendableGen {
    Set<Integer> getChunksToGen();

    boolean doGeneration(int chunkX, int chunkZ);
}
