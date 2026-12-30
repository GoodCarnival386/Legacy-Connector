package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/**
 * A class of both sides that names client classes links on a dedicated server when it did before the translation: the verifier is not made to load
 * ClientLevel or LocalPlayer by a recomputed frame or by the type a method reference captures. Each class is linked by the JVM itself, in a loader that
 * refuses client classes as a dedicated server does, and then run in one that has them.
 */
class ClientClassLinks1201Test {
    private static final String LEVEL = "net/minecraft/world/level/Level", READER = "net/minecraft/world/level/LevelReader";
    private static final String CLIENT = "net/minecraft/client/multiplayer/ClientLevel";
    private static final String MOD = "test/links/Common";

    private static final ClientClassLinks1201.Classes CLASSES = new ClientClassLinks1201.Classes() {
        @Override
        public boolean needsClient(String name) {
            return ClientClassLinks1201.isClientClass(name);
        }

        @Override
        public Boolean isInterface(String name) {
            return name.startsWith("unknown/") ? null : name.equals(READER);
        }

        @Override
        public boolean isSubclassOf(String name, String ancestor) {
            return name.equals(CLIENT) && (ancestor.equals(LEVEL) || ancestor.equals(READER));
        }
    };

    /** {@code static Object run(Level level, boolean client)} and helpers that take a Level. */
    private static byte[] mod(Consumer<MethodVisitor> body) {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS) {
            @Override
            protected String getCommonSuperClass(String a, String b) {
                return Set.of(LEVEL, CLIENT).containsAll(List.of(a, b)) ? LEVEL : "java/lang/Object";
            }
        };
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, MOD, null, "java/lang/Object", null);
        cw.visitField(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "kept", "L" + LEVEL + ";", null, null).visitEnd();
        MethodVisitor mix = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "mix", "(L" + LEVEL + ";JL" + LEVEL + ";I)Ljava/lang/Object;", null, null);
        mix.visitCode();
        mix.visitVarInsn(Opcodes.ALOAD, 0);
        mix.visitVarInsn(Opcodes.LLOAD, 1);
        mix.visitVarInsn(Opcodes.ILOAD, 4);
        mix.visitInvokeDynamicInsn("makeConcatWithConstants", "(L" + LEVEL + ";JI)Ljava/lang/String;", new Handle(Opcodes.H_INVOKESTATIC,
                "java/lang/invoke/StringConcatFactory", "makeConcatWithConstants", "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;"
                + "Ljava/lang/invoke/MethodType;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/invoke/CallSite;", false), "\1 \1 \1");
        end(mix);
        MethodVisitor name = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "name", "(L" + LEVEL + ";)Ljava/lang/Object;", null, null);
        name.visitCode();
        name.visitVarInsn(Opcodes.ALOAD, 0);
        name.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Object", "toString", "()Ljava/lang/String;", false);
        end(name);
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "run", "(L" + LEVEL + ";Z)Ljava/lang/Object;", null, null);
        mv.visitCode();
        body.accept(mv);
        end(mv);
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static void end(MethodVisitor mv) {
        mv.visitInsn(Opcodes.ARETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
    }

    private static void client(MethodVisitor mv) {
        mv.visitFieldInsn(Opcodes.GETSTATIC, CLIENT, "current", "L" + CLIENT + ";");
    }

    /** {@code X l = client ? ClientLevel.current : level;}, stored in local 2. */
    private static void pick(MethodVisitor mv) {
        Label server = new Label(), merge = new Label();
        mv.visitVarInsn(Opcodes.ILOAD, 1);
        mv.visitJumpInsn(Opcodes.IFEQ, server);
        client(mv);
        mv.visitVarInsn(Opcodes.ASTORE, 2);
        mv.visitJumpInsn(Opcodes.GOTO, merge);
        mv.visitLabel(server);
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitVarInsn(Opcodes.ASTORE, 2);
        mv.visitLabel(merge);
    }

    /** Refused on a server as translated, linked after the pass, and the same result on both sides. */
    private static void check(byte[] before, String clientResult, String serverResult) throws Exception {
        assertThrows(LinkageError.class, () -> run(before, true, false), "precondition: the verifier asks for the client class");
        byte[] after = ClientClassLinks1201.free(before, CLASSES);
        assertNotSame(before, after);
        assertEquals(serverResult, run(after, true, false));
        assertEquals(clientResult, run(after, false, true));
        assertEquals(serverResult, run(after, false, false));
    }

    @Test
    void aVariableDeclaredAsAnInterfaceLinks() throws Exception {
        check(mod(mv -> {
            pick(mv);
            mv.visitVarInsn(Opcodes.ALOAD, 2);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, READER, "read", "()Ljava/lang/Object;", true);
        }), "client", "level");
    }

    @Test
    void aValueOnTheStackAtTheMergeLinks() throws Exception {
        check(mod(mv -> {
            Label server = new Label(), merge = new Label();
            mv.visitVarInsn(Opcodes.ILOAD, 1);
            mv.visitJumpInsn(Opcodes.IFEQ, server);
            client(mv);
            mv.visitJumpInsn(Opcodes.GOTO, merge);
            mv.visitLabel(server);
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitLabel(merge);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, READER, "read", "()Ljava/lang/Object;", true);
        }), "client", "level");
    }

    @Test
    void theVariableIsCastWhereItsClassIsNeeded() throws Exception {
        // in a second variable, over a loop, into a field, as receiver and as argument with others above it
        check(mod(mv -> {
            pick(mv);
            mv.visitVarInsn(Opcodes.ALOAD, 2);
            mv.visitVarInsn(Opcodes.ASTORE, 3);
            mv.visitInsn(Opcodes.ICONST_2);
            mv.visitVarInsn(Opcodes.ISTORE, 4);
            Label loop = new Label();
            mv.visitLabel(loop);
            mv.visitVarInsn(Opcodes.ALOAD, 3);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, LEVEL, "read", "()Ljava/lang/Object;", false);
            mv.visitInsn(Opcodes.POP);
            mv.visitIincInsn(4, -1);
            mv.visitVarInsn(Opcodes.ILOAD, 4);
            mv.visitJumpInsn(Opcodes.IFNE, loop);
            mv.visitVarInsn(Opcodes.ALOAD, 3);
            mv.visitFieldInsn(Opcodes.PUTSTATIC, MOD, "kept", "L" + LEVEL + ";");
            mv.visitVarInsn(Opcodes.ALOAD, 3);
            mv.visitLdcInsn(5L);
            mv.visitVarInsn(Opcodes.ALOAD, 2);
            mv.visitIntInsn(Opcodes.BIPUSH, 7);
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, MOD, "mix", "(L" + LEVEL + ";JL" + LEVEL + ";I)Ljava/lang/Object;", false);
        }), "client 5 7", "level 5 7");
    }

    @Test
    void aVariableOfATryBlockLinks() throws Exception {
        check(mod(mv -> {
            Label start = new Label(), stop = new Label(), handler = new Label(), done = new Label(), skip = new Label();
            mv.visitTryCatchBlock(start, stop, handler, "java/lang/RuntimeException");
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitVarInsn(Opcodes.ASTORE, 2);
            mv.visitLabel(start);
            mv.visitVarInsn(Opcodes.ILOAD, 1);
            mv.visitJumpInsn(Opcodes.IFEQ, skip);
            client(mv);
            mv.visitVarInsn(Opcodes.ASTORE, 2);
            mv.visitInsn(Opcodes.NOP);
            mv.visitLabel(skip);
            mv.visitTypeInsn(Opcodes.NEW, "java/lang/IllegalStateException");
            mv.visitInsn(Opcodes.DUP);
            mv.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/IllegalStateException", "<init>", "()V", false);
            mv.visitInsn(Opcodes.ATHROW);
            mv.visitLabel(stop);
            mv.visitLabel(handler);
            mv.visitInsn(Opcodes.POP);
            mv.visitLabel(done);
            mv.visitVarInsn(Opcodes.ALOAD, 2);
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, MOD, "name", "(L" + LEVEL + ";)Ljava/lang/Object;", false);
        }), "client", "level");
    }

    @Test
    void aReferenceThatCapturesTheHelpersTypeLinks() throws Exception {
        check(mod(mv -> {
            Label server = new Label();
            mv.visitVarInsn(Opcodes.ILOAD, 1);
            mv.visitJumpInsn(Opcodes.IFEQ, server);
            client(mv);
            supplier(mv);
            mv.visitInsn(Opcodes.ARETURN);
            mv.visitLabel(server);
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            supplier(mv);
        }), "client", "level");
    }

    private static void supplier(MethodVisitor mv) {
        mv.visitInvokeDynamicInsn("get", "(L" + LEVEL + ";)Ljava/util/function/Supplier;", new Handle(Opcodes.H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory",
                "metafactory", "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;"
                + "Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;", false), Type.getType("()Ljava/lang/Object;"),
                new Handle(Opcodes.H_INVOKESTATIC, MOD, "name", "(L" + LEVEL + ";)Ljava/lang/Object;", false), Type.getType("()Ljava/lang/Object;"));
        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Supplier", "get", "()Ljava/lang/Object;", true);
    }

    @Test
    void whatNeedsNoCastIsLeftAlone() {
        byte[] noClient = mod(mv -> {
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, MOD, "name", "(L" + LEVEL + ";)Ljava/lang/Object;", false);
        });
        assertSame(noClient, ClientClassLinks1201.free(noClient, CLASSES));
        // the client type itself, an interface, and a type of an absent library, which may be an interface the value does not have
        byte[] fits = mod(mv -> {
            client(mv);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, CLIENT, "read", "()Ljava/lang/Object;", false);
            mv.visitInsn(Opcodes.POP);
            client(mv);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, READER, "read", "()Ljava/lang/Object;", true);
            mv.visitInsn(Opcodes.POP);
            client(mv);
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, MOD, "absent", "(Lunknown/Library;)Ljava/lang/Object;", false);
        });
        assertSame(fits, ClientClassLinks1201.free(fits, CLASSES));
    }

    /** The whole translation: a 1.20.1 class with a bound {@code mc.player::hasEffect} and {@code LevelReader l = level.isClientSide() ? mc.level : level}. */
    @ParameterizedTest
    @EnumSource(value = LegacyVersion.class, names = {"V1_20_1", "V1_19_2", "V1_18_2", "V1_16_5"})
    void aTranslatedClassLinksWhereTheOriginalDid(LegacyVersion source, @TempDir Path dir) throws Exception {
        String minecraft = "net/minecraft/client/Minecraft", player = "net/minecraft/client/player/LocalPlayer", effect = "net/minecraft/world/effect/MobEffect";
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, MOD, null, "java/lang/Object", null);
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "affected", "()Ljava/util/function/Predicate;", null, null);
        mv.visitCode();
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, minecraft, "getInstance", "()L" + minecraft + ";", false);
        mv.visitFieldInsn(Opcodes.GETFIELD, minecraft, "player", "L" + player + ";");
        mv.visitInvokeDynamicInsn("test", "(L" + player + ";)Ljava/util/function/Predicate;", new Handle(Opcodes.H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory",
                "metafactory", "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;"
                + "Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;", false), Type.getType("(Ljava/lang/Object;)Z"),
                new Handle(Opcodes.H_INVOKEVIRTUAL, player, "hasEffect", "(L" + effect + ";)Z", false), Type.getType("(L" + effect + ";)Z"));
        end(mv);
        mv = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "pick", "(L" + LEVEL + ";)L" + READER + ";", null, null);
        mv.visitCode();
        Label server = new Label(), merge = new Label();
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, LEVEL, "isClientSide", "()Z", false);
        mv.visitJumpInsn(Opcodes.IFEQ, server);
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, minecraft, "getInstance", "()L" + minecraft + ";", false);
        mv.visitFieldInsn(Opcodes.GETFIELD, minecraft, "level", "L" + CLIENT + ";");
        mv.visitVarInsn(Opcodes.ASTORE, 1);
        mv.visitJumpInsn(Opcodes.GOTO, merge);
        mv.visitLabel(server);
        mv.visitFrame(Opcodes.F_NEW, 1, new Object[] {LEVEL}, 0, null);
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitVarInsn(Opcodes.ASTORE, 1);
        mv.visitLabel(merge);
        mv.visitFrame(Opcodes.F_NEW, 2, new Object[] {LEVEL, READER}, 0, null);
        mv.visitVarInsn(Opcodes.ALOAD, 1);
        end(mv);
        cw.visitEnd();
        byte[] original = cw.toByteArray();
        link(original, true, Set.of(READER)).getName();

        Path input = dir.resolve("in.jar"), output = dir.resolve("out.jar");
        try (var out = new JarOutputStream(Files.newOutputStream(input))) {
            out.putNextEntry(new JarEntry(MOD + ".class"));
            out.write(original);
        }
        LegacyJar legacy = new LegacyJar(input);
        legacy.version = LegacyVersion.V1_20_1;
        legacy.sourceVersion = source;
        Forge1201Transformer t = new Forge1201Transformer(ShimIndex.empty());
        t.useSourceOf(legacy);
        t.transform(legacy, output, Map.of());
        try (var jar = new JarFile(output.toFile()); var in = jar.getInputStream(jar.getJarEntry(MOD + ".class"))) {
            byte[] translated = in.readAllBytes();
            assertFalse(new String(translated, java.nio.charset.StandardCharsets.ISO_8859_1).contains("(L" + player + ";)Ljava/util/function/Predicate;"),
                    "precondition: the reference became a helper's");
            assertTrue(link(translated, true, Set.of(READER)).getName().endsWith("Common"));
        }
    }

    private static Object run(byte[] mod, boolean server, boolean client) throws Exception {
        Class<?> c = link(mod, server, Set.of(READER));
        Class<?> level = c.getClassLoader().loadClass(LEVEL.replace('/', '.'));
        for (var m : c.getMethods()) if (m.getName().equals("run")) return m.invoke(null, level.getConstructor().newInstance(), client).toString();
        throw new AssertionError("run");
    }

    /** Links and initialises the class; game classes are small stand-ins, and a server has no client ones. */
    private static Class<?> link(byte[] mod, boolean server, Set<String> interfaces) throws Exception {
        Map<String, byte[]> defs = new HashMap<>();
        defs.put(MOD, mod);
        ClassLoader loader = new ClassLoader(ClientClassLinks1201Test.class.getClassLoader()) {
            @Override
            protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                synchronized (getClassLoadingLock(name)) {
                    Class<?> c = findLoadedClass(name);
                    if (c != null) return c;
                    String n = name.replace('.', '/');
                    if (server && ClientClassLinks1201.isClientClass(n)) throw new ClassNotFoundException(name + " for invalid dist DEDICATED_SERVER");
                    byte[] b = defs.get(n);
                    if (b == null && n.startsWith("net/minecraft/")) b = game(n, interfaces.contains(n));
                    return b == null ? super.loadClass(name, resolve) : defineClass(name, b, 0, b.length);
                }
            }
        };
        return Class.forName(MOD.replace('/', '.'), true, loader);
    }

    /** {@code interface LevelReader}, {@code class Level implements LevelReader}, {@code class ClientLevel extends Level}; any other class is empty. */
    private static byte[] game(String name, boolean isInterface) {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        boolean level = name.equals(LEVEL), client = name.equals(CLIENT);
        String parent = client ? LEVEL : "java/lang/Object";
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | (isInterface ? Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT : Opcodes.ACC_SUPER), name, null, parent,
                level ? new String[] {READER} : null);
        if (isInterface) {
            cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "read", "()Ljava/lang/Object;", null, null).visitEnd();
            cw.visitEnd();
            return cw.toByteArray();
        }
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        mv.visitCode();
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitMethodInsn(Opcodes.INVOKESPECIAL, parent, "<init>", "()V", false);
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        for (String m : List.of("read()Ljava/lang/Object;", "toString()Ljava/lang/String;")) {
            mv = cw.visitMethod(Opcodes.ACC_PUBLIC, m.substring(0, m.indexOf('(')), m.substring(m.indexOf('(')), null, null);
            mv.visitCode();
            mv.visitLdcInsn(client ? "client" : "level");
            end(mv);
        }
        if (client) {
            cw.visitField(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "current", "L" + CLIENT + ";", null, null).visitEnd();
            mv = cw.visitMethod(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
            mv.visitCode();
            mv.visitTypeInsn(Opcodes.NEW, CLIENT);
            mv.visitInsn(Opcodes.DUP);
            mv.visitMethodInsn(Opcodes.INVOKESPECIAL, CLIENT, "<init>", "()V", false);
            mv.visitFieldInsn(Opcodes.PUTSTATIC, CLIENT, "current", "L" + CLIENT + ";");
            mv.visitInsn(Opcodes.RETURN);
            mv.visitMaxs(0, 0);
            mv.visitEnd();
        }
        cw.visitEnd();
        return cw.toByteArray();
    }
}
