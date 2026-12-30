package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

/**
 * A mixin of AbstractArrow below a mixin of Entity reads the {@code random} its parent shadows ({@code this.random.nextFloat()} in an arrow's pickup sound). The
 * field is a {@code RandomSource} on 1.21.1: the read has to follow, whichever of the two classes comes first in the jar or is translated first.
 */
class InheritedShadowOrder1182Test implements Opcodes {
    private static final String ENTITY = "net/minecraft/world/entity/Entity";
    private static final String ARROW = "net/minecraft/world/entity/projectile/AbstractArrow";
    private static final String PARENT = "m/mixin/EntityMixin", BETWEEN = "m/mixin/ProjectileMixin", CHILD = "m/mixin/ArrowMixin";
    private static final String CONVERTED = ENTITY + ".random:" + Random1182Pass.SOURCE + " " + Random1182Pass.HELPER + ".random java/util/Random.nextFloat";

    private static ClassWriter mixin(String name, String superName, String target) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(V17, ACC_PUBLIC | ACC_SUPER | ACC_ABSTRACT, name, null, superName, null);
        var a = w.visitAnnotation("Lorg/spongepowered/asm/mixin/Mixin;", false);
        var targets = a.visitArray("value");
        targets.visit(null, Type.getObjectType(target));
        targets.visitEnd();
        a.visitEnd();
        var init = w.visitMethod(ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitVarInsn(ALOAD, 0);
        init.visitMethodInsn(INVOKESPECIAL, superName, "<init>", "()V", false);
        init.visitInsn(RETURN);
        init.visitMaxs(1, 1);
        return w;
    }

    /** {@code field}: Entity.random in the names of the jar. */
    private static Map<String, byte[]> classes(String field) {
        ClassWriter parent = mixin(PARENT, "java/lang/Object", ENTITY);
        var random = parent.visitField(ACC_PUBLIC, field, Random1182Pass.RANDOM, null, null);
        random.visitAnnotation("Lorg/spongepowered/asm/mixin/Shadow;", true).visitEnd();
        random.visitEnd();
        ClassWriter child = mixin(CHILD, BETWEEN, ARROW);
        var pitch = child.visitMethod(ACC_PRIVATE, "pitch", "()F", null, null);
        pitch.visitVarInsn(ALOAD, 0);
        pitch.visitFieldInsn(GETFIELD, CHILD, field, Random1182Pass.RANDOM);
        pitch.visitMethodInsn(INVOKEVIRTUAL, "java/util/Random", "nextFloat", "()F", false);
        pitch.visitInsn(FRETURN);
        pitch.visitMaxs(1, 1);
        Map<String, byte[]> out = new LinkedHashMap<>();
        out.put(PARENT, parent.toByteArray());
        out.put(BETWEEN, mixin(BETWEEN, PARENT, "net/minecraft/world/entity/projectile/Projectile").toByteArray());
        out.put(CHILD, child.toByteArray());
        return out;
    }

    private static ClassNode read(byte[] b) {
        ClassNode n = new ClassNode();
        new ClassReader(b).accept(n, 0);
        return n;
    }

    /** The field read and the calls after it, in order. */
    private static String pitch(ClassNode child) {
        List<String> out = new ArrayList<>();
        for (var in : child.methods.stream().filter(m -> m.name.equals("pitch")).findFirst().orElseThrow().instructions) {
            if (in instanceof FieldInsnNode f) out.add(f.owner + "." + f.name + ":" + f.desc);
            if (in instanceof MethodInsnNode c) out.add(c.owner + "." + c.name);
        }
        return String.join(" ", out);
    }

    private static String inAJar(Path dir, List<String> order) throws Exception {
        Path in = dir.resolve(order.get(0).replace('/', '_') + ".jar"), output = dir.resolve(order.get(0).replace('/', '_') + "-out.jar");
        Map<String, byte[]> classes = classes("f_19796_");
        try (var out = new JarOutputStream(Files.newOutputStream(in))) {
            out.putNextEntry(new JarEntry("m.mixins.json"));
            out.write("{\"required\": true, \"package\": \"m.mixin\", \"mixins\": [\"EntityMixin\", \"ProjectileMixin\", \"ArrowMixin\"]}".getBytes());
            for (String name : order) {
                out.putNextEntry(new JarEntry(name + ".class"));
                out.write(classes.get(name));
            }
        }
        LegacyJar legacy = new LegacyJar(in);
        legacy.version = LegacyVersion.V1_20_1;
        legacy.sourceVersion = LegacyVersion.V1_18_2;
        Forge1201Transformer t = new Forge1201Transformer(ShimIndex.empty());
        t.useSourceOf(legacy);
        t.transform(legacy, output, Map.of());
        try (var jar = new JarFile(output.toFile()); var stream = jar.getInputStream(jar.getJarEntry(CHILD + ".class"))) {
            return pitch(read(stream.readAllBytes()));
        }
    }

    @Test
    void theParentMixinIsFirstInTheJar(@TempDir Path dir) throws Exception {
        assertEquals(CONVERTED, inAJar(dir, List.of(PARENT, BETWEEN, CHILD)));
    }

    @Test
    void theParentMixinIsLastInTheJar(@TempDir Path dir) throws Exception {
        assertEquals(CONVERTED, inAJar(dir, List.of(CHILD, BETWEEN, PARENT)));
    }

    /** Both passes alone, in the order of the transformer: all inherited shadows first, then class by class. */
    private static String byThePasses(List<String> order) {
        Map<String, byte[]> classes = classes("random");
        Map<String, ClassNode> nodes = new LinkedHashMap<>();
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        for (String name : order) nodes.put(name, read(classes.get(name)));
        nodes.values().forEach(h::add);
        assertEquals(Map.of(CHILD, 1), InheritedShadows1201.applyAll(nodes.values(), h));
        for (ClassNode n : nodes.values()) Random1182Pass.apply(n, h);
        assertEquals(Random1182Pass.SOURCE, nodes.get(PARENT).fields.get(0).desc);
        return pitch(nodes.get(CHILD));
    }

    @Test
    void theParentMixinIsTranslatedFirst() {
        assertEquals(CONVERTED, byThePasses(List.of(PARENT, BETWEEN, CHILD)));
    }

    @Test
    void theParentMixinIsTranslatedLast() {
        assertEquals(CONVERTED, byThePasses(List.of(CHILD, BETWEEN, PARENT)));
    }
}
