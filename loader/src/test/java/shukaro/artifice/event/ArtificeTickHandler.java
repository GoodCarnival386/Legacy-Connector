package shukaro.artifice.event;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import shukaro.artifice.world.ISuspendableGen;

/** Test fixture written for ArtificeClusterQueue1710Test: it keeps and works off clusters by the same rules as the mod's handler, in code of its own. */
public class ArtificeTickHandler {
    public static final Map<Integer, ArrayDeque<ISuspendableGen>> WAITING = new HashMap<>();

    public static void queueGeneration(int dimension, ISuspendableGen cluster) {
        if (cluster.getChunksToGen().isEmpty()) return;
        WAITING.computeIfAbsent(dimension, d -> new ArrayDeque<>());
        WAITING.get(dimension).add(cluster);
    }

    /** One chunk of the first cluster that has one; the cluster leaves when it has none left. */
    public static void tick(int dimension) {
        ArrayDeque<ISuspendableGen> waiting = WAITING.get(dimension);
        if (waiting == null) return;
        for (ISuspendableGen cluster : waiting) {
            for (int chunk : cluster.getChunksToGen()) {
                cluster.doGeneration(chunk, chunk);
                if (cluster.getChunksToGen().isEmpty()) waiting.remove(cluster);
                return;
            }
        }
    }
}
