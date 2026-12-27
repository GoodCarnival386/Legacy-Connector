package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

/**
 * A made-up neighbour of 1.4.7 over its real names: {@code ze} is Entity (1.4.7 {@code lq}), {@code zi} the dropped item ({@code px}, whose {@code a} is the age, an int, and
 * {@code c} the hover start).
 */
class NeighbourNamesTest {
    private static NeighbourNames table() throws IOException {
        return NeighbourNames.parse("test", "1.4.7", new BufferedReader(new StringReader(String.join("\n",
                "C\tze\tlq", "C\tzi\tpx", "C\tzg\tnet/minecraft/src/Gone", "C\tpx\tpx",
                "F\tze\tu\tt", "F\tzi\td\tc", "F\tzi\ta\tfield_70294_a", "F\tpx\td\tc", "F\tpx\ta\tfield_70294_a",
                "M\tze\tq\t()V\tj_", "M\tze\tr\t()V\tfunc_1_gone"))));
    }

    /** The references plus fifteen that resolve in both, so that there are enough to judge by. */
    private static boolean better(String... refs) throws IOException {
        List<String> all = new ArrayList<>(List.of(refs));
        for (int i = 0; i < 15; i++) all.add("px d F");
        return few(all.toArray(String[]::new));
    }

    private static boolean few(String... refs) throws IOException {
        Set<String[]> set = new HashSet<>();
        for (String r : refs) set.add(r.split(" "));
        return table().better(set, Map.of("mod/Mine", new String[] {"ze"}));
    }

    @Test
    void takenWhenItResolvesMoreAndLosesNothing() throws IOException {
        assertTrue(better("ze u D", "ze q ()V", "zi d F"));
        assertTrue(better("mod/Mine q ()V"), "a method inherited by a class of the mod counts");
    }

    @Test
    void refusedWhenItLosesOne() throws IOException {
        assertFalse(better("ze u D", "ze q ()V", "zi d F", "lq j_ ()V"));
    }

    @Test
    void refusedWhenBothResolveTheSame() throws IOException {
        assertFalse(better("px d F"));
    }

    @Test
    void refusedWhenOnlyAFewMatchByChance() throws IOException {
        List<String> refs = new ArrayList<>(List.of("ze q ()V"));
        for (int i = 0; i < 14; i++) refs.add("lq zz" + i + " ()V"); // a game class, no such member
        for (int i = 0; i < 8; i++) refs.add("px d F");
        assertFalse(few(refs.toArray(String[]::new)), "9 of 9 known ones are resolved, but 14 are not known: no majority");
    }

    /** A 1.2.5 mod of a few recipes: every one of its references happens to exist in the neighbour. */
    @Test
    void refusedWithTooFewReferences() throws IOException {
        assertFalse(few("ze u D", "ze q ()V", "zi d F"));
    }

    @Test
    void aFieldOfAnotherKindOfTypeIsNoLossAndNoGain() throws IOException {
        assertTrue(better("ze u D", "ze q ()V", "px a Lur;"), "1.4.7's px.a is an int: the reference never linked there");
        assertFalse(better("ze u D", "ze q ()V", "px a I"), "a reference that links in 1.4.7 is a loss");
        assertFalse(better("px d Lur;"), "both resolve it: nothing gained");
    }

    /** 1.4.7: {@code lq.p} is Entity.worldObj (World), {@code lq.n} Entity.riddenByEntity (Entity); {@code zi} is the dropped item in the neighbour. */
    @Test
    void aFieldOfAnUnrelatedClassIsNoLoss() throws IOException {
        assertTrue(better("ze u D", "ze q ()V", "lq p Lzi;"), "a dropped item is no World");
    }

    @Test
    void aFieldWhoseTypeMayStillFitIsALoss() throws IOException {
        assertFalse(better("ze u D", "ze q ()V", "lq n Lzi;"), "a dropped item is an Entity");
        assertFalse(better("ze u D", "ze q ()V", "lq n Lmod/api/Thing;"), "a type we do not know");
        assertFalse(better("ze u D", "ze q ()V", "lq n Lmod/Mine;"), "the mod's own class");
        assertFalse(better("ze u D", "ze q ()V", "px a F"), "a float for an int: both primitive");
    }

    @Test
    void namesTheFieldsAndBothTypes() throws IOException {
        Set<String[]> refs = new HashSet<>(List.of(new String[] {"zi", "d", "F"}, new String[] {"px", "a", "Lzi;"}));
        assertEquals(List.of("px.a: the jar wants Lnet/minecraft/src/EntityItem;, 1.4.7 has I age"), table().score(refs, Map.of()).otherKind());
    }

    @Test
    void renamesReferencesOverridesAndInheritedMembers() throws IOException {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "mod/Mine", null, "ze", null);
        MethodVisitor m = cw.visitMethod(Opcodes.ACC_PUBLIC, "q", "()V", null, null);
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitMethodInsn(Opcodes.INVOKESPECIAL, "ze", "q", "()V", false);
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitFieldInsn(Opcodes.GETFIELD, "mod/Mine", "u", "D"); // through the mod's class
        m.visitInsn(Opcodes.POP2);
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "zi", "q", "()V", false); // declared by Entity
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "ze", "r", "()V", false); // gone in 1.4.7
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "zg", "a", "()V", false); // its class is gone
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "k", "(Lzi;)Lze;", null, null).visitEnd(); // the mod's own
        cw.visitEnd();
        Map<String, byte[]> jar = new HashMap<>(Map.of("mod/Mine", cw.toByteArray()));
        table().rename(jar, "1.4.7");

        ClassNode node = new ClassNode();
        new ClassReader(jar.get("mod/Mine")).accept(node, 0);
        assertEquals("lq", node.superName);
        assertEquals(List.of("j_()V", "k(Lpx;)Llq;"), node.methods.stream().map(x -> x.name + x.desc).toList());
        List<String> refs = new ArrayList<>();
        for (var i : node.methods.get(0).instructions) {
            if (i instanceof MethodInsnNode c) refs.add(c.owner + "." + c.name);
            if (i instanceof FieldInsnNode f) refs.add(f.owner + "." + f.name);
        }
        assertEquals(List.of("lq.j_", "mod/Mine.t", "px.j_", "lq.func_1_gone", "net/minecraft/src/Gone.a"), refs);
    }

    /** A made-up 1.6.2 over 1.6.4's real names: {@code qq} is World (1.6.4 {@code abw}). */
    @Test
    void aJarOfAnotherReleaseOf16IsTakenOnlyWhenItLosesNothing(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws IOException {
        NeighbourNames n = NeighbourNames.parse("test", "1.6.4", new BufferedReader(new StringReader(String.join("\n",
                "C\tqq\tabw", "F\tqq\tx\td", "M\tqq\ty\t()Lzz;\tu"))));
        assertTrue(score(n, dir.resolve("old.jar"), "qq", "x", 20).better(), "names only the neighbour has");
        assertFalse(score(n, dir.resolve("new.jar"), "abw", "d", 20).better(), "a 1.6.4 jar: nothing gained");
    }

    /** The score of a generated jar that reads {@code owner.name} {@code times} times under distinct descriptors. */
    private static NeighbourNames.Score score(NeighbourNames n, java.nio.file.Path jar, String owner, String name, int times) throws IOException {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "mod/Mine", null, "java/lang/Object", null);
        MethodVisitor m = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "read", "()V", null, null);
        m.visitCode();
        for (int i = 0; i < times; i++) {
            m.visitInsn(Opcodes.ACONST_NULL);
            m.visitFieldInsn(Opcodes.GETFIELD, owner, name, "Lmod/T" + i + ";");
            m.visitInsn(Opcodes.POP);
        }
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        cw.visitEnd();
        try (var out = new java.util.zip.ZipOutputStream(java.nio.file.Files.newOutputStream(jar))) {
            out.putNextEntry(new java.util.zip.ZipEntry("mod/Mine.class"));
            out.write(cw.toByteArray());
        }
        Map<String, String[]> supers = new HashMap<>();
        try (var zip = new java.util.zip.ZipFile(jar.toFile())) {
            return n.score(NeighbourNames.references(zip, supers), supers);
        }
    }

    /** The jar's {@code zi} extends what the game's dropped item does ({@code ze}): a replacement of it, whose own field is the game's. */
    @Test
    void aReplacedGameClassDeclaresGameMembers() throws IOException {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "zi", null, "ze", null);
        MethodVisitor m = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "read", "(Lzi;)V", null, null);
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitFieldInsn(Opcodes.GETFIELD, "zi", "d", "F");
        m.visitInsn(Opcodes.POP);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        cw.visitEnd();
        Map<String, byte[]> jar = new HashMap<>(Map.of("zi", cw.toByteArray()));
        table().rename(jar, "1.4.7");
        ClassNode node = new ClassNode();
        new ClassReader(jar.get("zi")).accept(node, 0);
        List<String> refs = new ArrayList<>();
        for (var i : node.methods.get(0).instructions) if (i instanceof FieldInsnNode f) refs.add(f.name);
        assertEquals(List.of("c"), refs);
    }

    /** A field the mod's class declares hides the game's of the same letters, before and after the renaming. */
    @Test
    void theModsOwnFieldKeepsItsNameAndHidesNoOther() throws IOException {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "mod/Hides", null, "ze", null);
        cw.visitField(Opcodes.ACC_PUBLIC, "u", "D", null, null).visitEnd();
        cw.visitField(Opcodes.ACC_PUBLIC, "t", "D", null, null).visitEnd();
        read(cw, "mod/Hides", "u");
        read(cw, "mod/Hides", "t");
        cw.visitEnd();
        ClassWriter other = new ClassWriter(0);
        other.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "mod/Other", null, "ze", null);
        other.visitField(Opcodes.ACC_PUBLIC, "t", "D", null, null).visitEnd();
        read(other, "mod/Other", "u"); // the game's, which is called t in the supported release
        read(other, "mod/Other", "t");
        other.visitEnd();
        Map<String, byte[]> jar = new HashMap<>(Map.of("mod/Hides", cw.toByteArray(), "mod/Other", other.toByteArray()));
        table().rename(jar, "1.4.7");
        assertEquals(List.of("u", "t"), fields(jar.get("mod/Hides")));
        assertEquals(List.of("mod/Hides.u", "mod/Hides.t"), reads(jar.get("mod/Hides")));
        assertEquals(List.of("lq.t", "mod/Other.t"), reads(jar.get("mod/Other")));
    }

    private static void read(ClassWriter cw, String owner, String field) {
        MethodVisitor m = cw.visitMethod(Opcodes.ACC_PUBLIC, "read" + field, "()V", null, null);
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitFieldInsn(Opcodes.GETFIELD, owner, field, "D");
        m.visitInsn(Opcodes.POP2);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(2, 1);
        m.visitEnd();
    }

    private static List<String> fields(byte[] cls) {
        ClassNode node = new ClassNode();
        new ClassReader(cls).accept(node, 0);
        return node.fields.stream().map(f -> f.name).toList();
    }

    private static List<String> reads(byte[] cls) {
        ClassNode node = new ClassNode();
        new ClassReader(cls).accept(node, 0);
        List<String> out = new ArrayList<>();
        for (var m : node.methods) for (var i : m.instructions) if (i instanceof FieldInsnNode f) out.add(f.owner + "." + f.name);
        return out;
    }

    /** A mod class in the default package that has the letters of a game class is the mod's. */
    @Test
    void theJarsOwnClassKeepsItsName() throws IOException {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "zi", null, "java/lang/Object", null);
        cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "q", "()V", null, null).visitEnd();
        cw.visitEnd();
        Map<String, byte[]> jar = new HashMap<>(Map.of("zi", cw.toByteArray()));
        table().rename(jar, "1.4.7");
        ClassNode node = new ClassNode();
        new ClassReader(jar.get("zi")).accept(node, 0);
        assertEquals("zi", node.name);
        assertEquals("q", node.methods.get(0).name);
    }

    /** Two neighbours that explain a jar equally well: the declared release is taken, else the nearest one. */
    @Test
    void aDeclarationDecidesBetweenReleasesWithTheSameLetters() throws IOException {
        String rows = "C\tzi\tpx\nF\tzi\tqq\tc";
        List<NeighbourNames> tables = new ArrayList<>();
        for (String id : List.of("1.4.2", "1.4.1")) tables.add(NeighbourNames.parse(id, "1.4.7", new BufferedReader(new StringReader(rows))));
        Set<String[]> refs = new HashSet<>();
        for (int i = 0; i < 20; i++) refs.add(new String[] {"zi", "qq", "Lmod/T" + i + ";"});
        assertEquals("1.4.2", NeighbourNames.pick(tables.iterator(), refs, Map.of(), null));
        assertEquals("1.4.1", NeighbourNames.pick(tables.iterator(), refs, Map.of(), "1.4.1"));
        assertEquals("1.4.2", NeighbourNames.pick(tables.iterator(), refs, Map.of(), "1.6.2"), "a declaration nobody updated");
        assertEquals("1.4.1", NeighbourNames.pick(tables.iterator(), Set.<String[]>of(new String[] {"zi", "qq", "F"}), Map.of(), "1.4.1"), "few references are enough beside a declaration");
        assertEquals(null, NeighbourNames.pick(tables.iterator(), Set.<String[]>of(new String[] {"zi", "qq", "F"}), Map.of(), null), "few references alone are not");
    }

    @Test
    void onlyADeclarationOfOneReleaseCounts() {
        assertEquals("1.6.2", NeighbourNames.declared(List.of("[1.6.2]")));
        assertEquals(null, NeighbourNames.declared(List.of("[1.6.2,1.6.4]")));
        assertEquals(null, NeighbourNames.declared(List.of("[1.5,)", "1.4")));
        assertEquals("1.4.5", NeighbourNames.declared(List.of("1.4.5", "Minecraft 1.4.5")));
    }

    @Test
    void everyNeighbourHasAFolderAndALine() {
        assertEquals(12, NeighbourNames.FOLDERS.size());
        assertEquals("1.6.4", NeighbourNames.baseOf("1.6.3"));
        assertEquals("1.5.2", NeighbourNames.baseOf("1.5"));
        assertEquals("1.4.7", NeighbourNames.baseOf("1.4"));
        assertEquals(null, NeighbourNames.baseOf("1.6.4"));
    }
}
