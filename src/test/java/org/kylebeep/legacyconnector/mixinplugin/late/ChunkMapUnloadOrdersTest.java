package org.kylebeep.legacyconnector.mixinplugin.late;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * What {@code ChunkMapStaleUnloadMixin} rests on, read from the game's own class: the only places that put a chunk into the maps and take it out, and the save behind the
 * one that lets it go. A game version that adds a place fails here, and the reasoning in the mixin has to be read again.
 */
class ChunkMapUnloadOrdersTest {
    private static final String MAP = "net/minecraft/server/level/ChunkMap";

    @Test
    void aChunkLeavesTheMapsOnlyThroughTheOrderThatSavesIt() throws Exception {
        ClassNode game = game();
        assertEquals(Map.of("processUnloads", List.of("remove(J)"), "updateChunkScheduling", List.of("put(JLjava/lang/Object;)")), changes(game, "updatingChunkMap"));
        assertEquals(Map.of("processUnloads", List.of("put(JLjava/lang/Object;)"), "updateChunkScheduling", List.of("remove(J)"), "lambda$scheduleUnload",
                List.of("remove(JLjava/lang/Object;)")), changes(game, "pendingUnloads"));
    }

    @Test
    void everyChunkToBeUnloadedGetsItsOrderAtOnceAndTheOrderSavesBehindTheRemove() throws Exception {
        ClassNode game = game();
        List<String> drop = calls(game, "processUnloads");
        int out = drop.indexOf("remove"), in = drop.indexOf("put");
        assertEquals(List.of("remove", "put", "scheduleUnload"), drop.subList(out, in + 2), drop.toString());
        List<String> order = calls(game, "lambda$scheduleUnload");
        int ready = order.indexOf("isReadyForSaving"), taken = order.indexOf("remove"), save = order.indexOf("save");
        assertEquals(List.of("isReadyForSaving", "scheduleUnload", "getLatestChunk", "remove"), order.subList(ready, taken + 1), order.toString());
        assertEquals(true, save > taken, order.toString());
    }

    @Test
    void worldGenerationTakesHoldOfChunksInTheUpdatingMapOnly() throws Exception {
        ClassNode game = game();
        assertEquals(List.of("get", "increaseGenerationRefCount"), calls(game, "acquireGeneration"));
    }

    private static ClassNode game() throws Exception {
        ClassNode node = new ClassNode();
        try (InputStream in = ChunkMapUnloadOrdersTest.class.getClassLoader().getResourceAsStream(MAP + ".class")) {
            new ClassReader(in).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        return node;
    }

    /** Method -> the changing calls on the field's map. The call that follows a read of the field is the one made on it: vanilla never keeps it in a local. */
    private static Map<String, List<String>> changes(ClassNode game, String field) {
        Map<String, List<String>> out = new TreeMap<>();
        for (MethodNode m : game.methods) {
            boolean read = false;
            for (var insn : m.instructions) {
                if (insn instanceof FieldInsnNode f && f.owner.equals(MAP) && f.name.equals(field)) read = true;
                else if (read && insn instanceof MethodInsnNode call && call.owner.startsWith("it/unimi/dsi/fastutil/longs/Long2Object")) {
                    read = false;
                    if (List.of("get", "isEmpty", "size", "values", "clone", "containsKey", "long2ObjectEntrySet", "<init>").contains(call.name)) continue;
                    out.computeIfAbsent(name(m), n -> new ArrayList<>()).add(call.name + call.desc.substring(0, call.desc.indexOf(')') + 1));
                }
            }
        }
        return out;
    }

    private static List<String> calls(ClassNode game, String method) {
        List<String> out = new ArrayList<>();
        for (MethodNode m : game.methods) {
            if (!name(m).equals(method)) continue;
            for (var insn : m.instructions) if (insn instanceof MethodInsnNode call) out.add(call.name);
        }
        return out;
    }

    private static String name(MethodNode m) {
        return m.name.startsWith("lambda$") ? m.name.substring(0, m.name.lastIndexOf('$')) : m.name;
    }
}
