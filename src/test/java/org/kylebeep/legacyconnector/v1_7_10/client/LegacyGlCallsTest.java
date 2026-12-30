package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * No OpenGL call of an old mod does nothing without anyone knowing: each one LWJGL 2 had exists, does something, never reaches a driver call the core
 * profile lacks (which ends the game), or stands with its reason in {@code gl-calls-without-effect.tsv}.
 */
class LegacyGlCallsTest {
    private static final String REAL = "org/lwjgl/opengl/";
    /** What a call without effect may still contain: the recorder, the log's note and the question for the thread. */
    private static final Set<String> NO_EFFECT = Set.of("org/kylebeep/legacyconnector/client/renderoracle/RenderTrace", "org/kylebeep/legacyconnector/v1_7_10/client/GlNotes",
            "com/mojang/blaze3d/systems/RenderSystem");
    private final Map<String, ClassNode> classes = new HashMap<>();

    @ParameterizedTest
    @ValueSource(strings = {"v1_7_10", "v1_12_2"})
    void everyCallHasAnEffectOrAReason(String shim) throws IOException {
        Set<String> reasons = new TreeSet<>(), silent = new TreeSet<>(), broken = new TreeSet<>();
        for (String[] line : table("gl-calls-without-effect.tsv")) reasons.add(line[0] + "." + line[1]);
        for (String[] call : table("lwjgl2-gl-calls.tsv")) {
            String fault = fault(shim, call[0], call[1], call[2]);
            if (fault == null) continue;
            if (fault.isEmpty()) silent.add(call[0] + "." + call[1]);
            else if (!reasons.contains(call[0] + "." + call[1])) broken.add(call[0] + "." + call[1] + call[2] + ": " + fault);
        }
        Set<String> unexplained = new TreeSet<>(silent), settled = new TreeSet<>(reasons);
        unexplained.removeAll(reasons);
        for (String[] call : table("lwjgl2-gl-calls.tsv")) if (fault(shim, call[0], call[1], call[2]) != null) settled.remove(call[0] + "." + call[1]);
        assertEquals("", String.join("\n", broken), "calls that are missing or reach a function the core profile lacks");
        assertEquals("", String.join("\n", unexplained), "calls that do nothing without a reason");
        assertEquals("", String.join("\n", settled), "calls that do something now: take them off the list");
    }

    /** A mod asks for an extension by reading a field: each one LWJGL 2 had is there to be read. */
    @ParameterizedTest
    @ValueSource(strings = {"v1_7_10", "v1_12_2"})
    void everyExtensionCanBeAskedFor(String shim) throws IOException {
        Set<String> missing = new TreeSet<>();
        for (String[] line : table("lwjgl2-capabilities.txt")) missing.add(line[0]);
        for (ClassNode c = read("legacyconnector/" + shim + "/" + REAL + "ContextCapabilities"); c != null; c = read(c.superName)) c.fields.forEach(f -> missing.remove(f.name));
        assertEquals("", String.join(" ", missing));
    }

    /** Null: it does something. Empty: it does nothing. Else what is wrong. */
    private String fault(String shim, String owner, String name, String desc) throws IOException {
        String at = "legacyconnector/" + shim + "/" + REAL + owner;
        if (read(at) == null) at = REAL + owner;
        for (ClassNode c = read(at); c != null; c = c.superName == null ? null : read(c.superName)) {
            for (MethodNode m : c.methods) {
                if (!m.name.equals(name) || !m.desc.equals(desc)) continue;
                if (c.name.startsWith(REAL)) return core(c.name, name, desc) ? null : "the driver's own";
                boolean effect = false;
                for (AbstractInsnNode i : m.instructions) {
                    if (i instanceof FieldInsnNode f && (f.getOpcode() == Opcodes.PUTSTATIC || f.getOpcode() == Opcodes.PUTFIELD)) effect = true;
                    if (!(i instanceof MethodInsnNode call)) continue;
                    if (call.owner.startsWith(REAL) && call.name.startsWith("gl") && !core(call.owner, call.name, call.desc)) return "calls " + call.owner + "." + call.name;
                    if (!NO_EFFECT.contains(call.owner) && !call.owner.startsWith("java/lang/")) effect = true;
                }
                return effect ? null : "";
            }
        }
        return "missing";
    }

    /** Whether LWJGL has the call among those of the core profile ({@code GL11C} beside {@code GL11}). */
    private boolean core(String owner, String name, String desc) throws IOException {
        ClassNode c = read(owner.endsWith("C") ? owner : owner + "C");
        return c != null && c.methods.stream().anyMatch(m -> m.name.equals(name) && m.desc.equals(desc));
    }

    private ClassNode read(String name) throws IOException {
        if (classes.containsKey(name)) return classes.get(name);
        ClassNode node = null;
        try (InputStream in = LegacyGlCallsTest.class.getClassLoader().getResourceAsStream(name + ".class")) {
            if (in != null) new ClassReader(in).accept(node = new ClassNode(), ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        classes.put(name, node);
        return node;
    }

    private static List<String[]> table(String name) throws IOException {
        List<String[]> out = new ArrayList<>();
        try (var in = new BufferedReader(new InputStreamReader(LegacyGlCallsTest.class.getResourceAsStream("/legacyconnector/" + name), StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null;) if (!line.isBlank() && !line.startsWith("#")) out.add(line.split("\t"));
        }
        return out;
    }
}
