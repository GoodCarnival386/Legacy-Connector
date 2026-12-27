package org.kylebeep.legacyconnector.loader.transform.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;
import shukaro.artifice.world.ISuspendableGen;

/** The queue keeps the one cluster per dimension that is ever worked on, and the same blocks are placed as with all of them kept. */
class ArtificeClusterQueue1710Test {
    private static final String HANDLER = "shukaro/artifice/event/ArtificeTickHandler";

    private static ClassNode read() throws IOException {
        ClassNode node = new ClassNode();
        try (var in = ArtificeClusterQueue1710Test.class.getResourceAsStream("/" + HANDLER + ".class")) {
            new ClassReader(in).accept(node, 0);
        }
        return node;
    }

    /** The handler in a loader of its own, with its own static queue. */
    private static Class<?> handler(boolean fixed) throws IOException {
        ClassNode node = read();
        if (fixed) assertEquals(1, ArtificeClusterQueue1710.apply(node, LegacyVersion.V1_7_10));
        ClassWriter out = new ClassWriter(0);
        node.accept(out);
        byte[] code = out.toByteArray();
        return new ClassLoader(ArtificeClusterQueue1710Test.class.getClassLoader()) {
            Class<?> define() {
                return defineClass(HANDLER.replace('/', '.'), code, 0, code.length);
            }
        }.define();
    }

    /** As the mod's clusters: it places some blocks each time, may reach another chunk, and never gives up one. */
    private static final class Cluster implements ISuspendableGen {
        final int id;
        final Random random;
        final Set<Integer> chunks = new TreeSet<>();
        final List<String> placed;

        Cluster(int id, List<String> placed) {
            this.id = id;
            this.random = new Random(id);
            this.placed = placed;
            doGeneration(id, id);
        }

        @Override
        public Set<Integer> getChunksToGen() {
            return chunks;
        }

        @Override
        public boolean doGeneration(int chunkX, int chunkZ) {
            chunks.add(chunkX);
            if (random.nextInt(4) == 0) chunks.add(chunkX + 1);
            for (int i = random.nextInt(5); i >= 0; i--) placed.add(id + " in " + chunkX + ": " + random.nextInt(4096));
            return true;
        }
    }

    private static List<String> run(Class<?> handler) throws ReflectiveOperationException {
        List<String> placed = new ArrayList<>();
        var queue = handler.getMethod("queueGeneration", int.class, ISuspendableGen.class);
        var tick = handler.getMethod("tick", int.class);
        for (int i = 0; i < 500; i++) {
            queue.invoke(null, i % 3 == 0 ? -1 : 0, new Cluster(i, placed));
            tick.invoke(null, 0);
            tick.invoke(null, -1);
            tick.invoke(null, 7);
        }
        return placed;
    }

    @SuppressWarnings("unchecked")
    private static Map<Integer, ArrayDeque<ISuspendableGen>> waiting(Class<?> handler) throws ReflectiveOperationException {
        return (Map<Integer, ArrayDeque<ISuspendableGen>>) handler.getField("WAITING").get(null);
    }

    @Test
    void oneClusterIsKeptAndTheSameBlocksArePlaced() throws Exception {
        Class<?> before = handler(false), after = handler(true);
        List<String> blocks = run(before);
        assertTrue(blocks.size() > 1500);
        assertEquals(blocks, run(after));
        assertEquals(500, waiting(before).values().stream().mapToInt(ArrayDeque::size).sum());
        assertEquals(1, waiting(after).get(0).size());
        assertEquals(1, waiting(after).get(-1).size());
        assertEquals(1, ((Cluster) waiting(after).get(0).peek()).id);
    }

    @Test
    void otherClassesAndVersionsStay() throws IOException {
        assertEquals(0, ArtificeClusterQueue1710.apply(read(), LegacyVersion.V1_12_2));
        ClassNode other = read();
        other.name = "some/mod/TickHandler";
        assertEquals(0, ArtificeClusterQueue1710.apply(other, LegacyVersion.V1_7_10));
    }
}
