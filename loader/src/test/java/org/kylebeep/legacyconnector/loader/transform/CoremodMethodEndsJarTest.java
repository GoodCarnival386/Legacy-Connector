package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.mapping.McpMappings;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** The jar with the transformer gets the mixin for the code it put into a method, for the methods the shim class declares itself. */
class CoremodMethodEndsJarTest {
    private static final String TAG = "net/minecraft/nbt/NBTTagCompound", EMPTY = "func_82582_d", COPY = "func_74737_b";
    @TempDir Path temp;

    @AfterEach
    void forget() {
        CoremodAdditionMixins.clear();
    }

    private static ClassNode tag(boolean patched) {
        ClassNode c = new ClassNode();
        c.name = TAG;
        c.superName = "java/lang/Object";
        c.version = Opcodes.V1_8;
        for (String name : new String[] {EMPTY, COPY}) {
            MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, "()Z", null, null);
            if (patched) {
                m.visitIntInsn(Opcodes.BIPUSH, 7);
                m.visitMethodInsn(Opcodes.INVOKESTATIC, "my/Hooks", "enter", "(I)V", false);
            }
            m.visitInsn(Opcodes.ICONST_0);
            m.visitInsn(Opcodes.IRETURN);
            m.visitMaxs(1, 1);
            c.methods.add(m);
        }
        return c;
    }

    private Map<String, byte[]> added(LegacyVersion version, String... classes) throws Exception {
        CoremodAdditionMixins.record(version.id(), List.of(new CoremodHookScan.Change("my.Transformer", TAG, false, tag(false), tag(true))));
        String readable = McpMappings.forVersion(version).method(EMPTY);
        ClassInfo info = new ClassInfo(version.shimPrefix() + TAG, "java/lang/Object", List.of(), Opcodes.ACC_PUBLIC);
        info.methods.put((readable != null ? readable : EMPTY) + "()Z", Opcodes.ACC_PUBLIC); // it does not declare the other one
        LegacyJar jar = new LegacyJar(Files.write(temp.resolve("my.jar"), new byte[0]));
        jar.version = version;
        jar.mods.add(null);
        Map<String, byte[]> in = new HashMap<>();
        for (String c : classes) in.put(c, new byte[0]);
        CoremodAdditionMixins.addTo(jar, in, new ShimIndex(Map.of(info.name, info)));
        for (String c : classes) in.remove(c);
        return in;
    }

    @Test
    void theJarWithTheTransformerGetsTheMixin() throws Exception {
        for (LegacyVersion version : new LegacyVersion[] {LegacyVersion.V1_12_2, LegacyVersion.V1_7_10}) {
            Map<String, byte[]> added = added(version, "my/Transformer", "my/Hooks");
            assertEquals(1, added.size(), added.keySet().toString());
            assertTrue(added.keySet().iterator().next().endsWith("/NBTTagCompoundEnds"), added.keySet().toString());
            ClassNode mixin = new ClassNode();
            new ClassReader(added.values().iterator().next()).accept(mixin, 0);
            assertEquals(List.of("mcc$head$0$" + EMPTY), mixin.methods.stream().map(m -> m.name).toList());
            String readable = McpMappings.forVersion(version).method(EMPTY);
            assertTrue(mixin.methods.getFirst().visibleAnnotations.getFirst().values.contains(List.of((readable != null ? readable : EMPTY) + "()Z")));
        }
        assertEquals(Map.of(), added(LegacyVersion.V1_12_2, "other/Type"));
    }
}
