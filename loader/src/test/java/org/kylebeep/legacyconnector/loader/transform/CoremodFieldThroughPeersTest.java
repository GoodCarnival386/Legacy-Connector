package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

/**
 * A coremod adds a field to Block and patches every block class to read it, naming the block class as the field's owner. The read has to reach the per-object
 * state wherever the superclasses between that class and Block are: 1.21.1's block has no such field, and a read left alone throws NoSuchFieldError
 * each time the method runs (a block whose icon method was patched this way kept its plain cube).
 */
class CoremodFieldThroughPeersTest {
    private static final String BLOCK = "net/minecraft/block/Block";
    @TempDir Path temp;

    @BeforeEach
    void aCoremodAddsAFieldToBlock() {
        ClassNode before = new ClassNode();
        before.name = BLOCK;
        before.superName = "java/lang/Object";
        ClassNode after = new ClassNode();
        after.name = BLOCK;
        after.superName = "java/lang/Object";
        after.fields.add(new FieldNode(Opcodes.ACC_PROTECTED, "marked", "Z", null, null));
        CoremodAdditionMixins.record(LegacyVersion.V1_7_10.id(), List.of(new CoremodHookScan.Change("t", BLOCK, false, before, after)));
    }

    @AfterEach
    void forget() {
        CoremodAdditionMixins.clear();
    }

    private static byte[] type(String name, String superName, boolean declares) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, name, null, superName, null);
        if (declares) w.visitField(Opcodes.ACC_PROTECTED, "marked", "Z", null, null).visitEnd();
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, "read", "()Z", null, null);
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitFieldInsn(Opcodes.GETFIELD, name, "marked", "Z");
        m.visitInsn(Opcodes.IRETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private LegacyJar jar(String file, Map<String, byte[]> classes) throws Exception {
        Path path = temp.resolve(file);
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(path))) {
            for (var e : classes.entrySet()) {
                out.putNextEntry(new JarEntry(e.getKey() + ".class"));
                out.write(e.getValue());
                out.closeEntry();
            }
        }
        LegacyJar jar = new LegacyJar(path);
        jar.version = LegacyVersion.V1_7_10;
        return jar;
    }

    /** What {@code mod/Mine.read} does in the translated jar: "field" (left alone) or "state:<key>". */
    private String read(Map<String, byte[]> library, Map<String, byte[]> own) throws Exception {
        LegacyJarTransformer transformer = new LegacyJarTransformer(new ShimIndex(Map.of()), getClass().getClassLoader()).patcher((jar, name, bytes) -> bytes);
        PeerClasses peers = new PeerClasses();
        if (!library.isEmpty()) peers.add(transformer.scan(jar("library.jar", library)));
        Path output = temp.resolve("translated.jar");
        transformer.transform(jar("mine.jar", own), output, peers.classes());
        try (ZipFile zip = new ZipFile(output.toFile())) {
            ClassNode node = new ClassNode();
            new ClassReader(zip.getInputStream(zip.getEntry("mod/Mine.class"))).accept(node, 0);
            List<String> out = new ArrayList<>();
            for (var m : node.methods) {
                if (!m.name.equals("read")) continue;
                String key = "";
                for (var i : m.instructions) {
                    if (i instanceof LdcInsnNode l) key = String.valueOf(l.cst);
                    if (i instanceof FieldInsnNode) out.add("field");
                    if (i instanceof MethodInsnNode c && c.owner.equals(CoremodAddedFields.FIELDS)) out.add("state:" + key);
                }
            }
            return String.join(" ", out);
        }
    }

    @Test
    void aClassOfTheSameJarDirectlyOverBlock() throws Exception {
        assertEquals("state:Block.marked", read(Map.of(), Map.of("mod/Mine", type("mod/Mine", BLOCK, false))));
    }

    @Test
    void theSuperclassIsInAnotherJar() throws Exception {
        assertEquals("state:Block.marked", read(Map.of("lib/Base", type("lib/Base", "lib/Deep", false), "lib/Deep", type("lib/Deep", BLOCK, false)),
                Map.of("mod/Mine", type("mod/Mine", "mod/Own", false), "mod/Own", type("mod/Own", "lib/Base", false))));
    }

    @Test
    void aGameClassIsBetweenTheModsAndThePatchedOne() throws Exception {
        assertEquals("state:Block.marked", read(Map.of(), Map.of("mod/Mine", type("mod/Mine", "net/minecraft/block/BlockContainer", false))));
        assertEquals("state:Block.marked", read(Map.of("lib/Base", type("lib/Base", "net/minecraft/block/BlockContainer", false)),
                Map.of("mod/Mine", type("mod/Mine", "lib/Base", false))));
    }

    /** A field of the same name that a mod's own class declares stays that class's field. */
    @Test
    void aModsOwnFieldOfThatNameStaysAField() throws Exception {
        assertEquals("field", read(Map.of(), Map.of("mod/Mine", type("mod/Mine", BLOCK, true))));
        assertEquals("field", read(Map.of("lib/Base", type("lib/Base", BLOCK, true)), Map.of("mod/Mine", type("mod/Mine", "lib/Base", false))));
    }
}
