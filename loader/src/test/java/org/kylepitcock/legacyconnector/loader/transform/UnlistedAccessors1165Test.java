package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** BYG 1.3.5 (1.16.5): its ShovelItemAccess is missing from byg.mixins.json; on 1.21.1's Mixin the mod's call to it failed the start. */
class UnlistedAccessors1165Test {
    private static byte[] mixin(String name, boolean accessor, boolean isInterface) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC | (isInterface ? Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT : 0), name, null, "java/lang/Object", null);
        w.visitAnnotation("Lorg/spongepowered/asm/mixin/Mixin;", false).visitEnd();
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "getThing", "()Ljava/util/Map;", null, null);
        if (accessor) m.visitAnnotation("Lorg/spongepowered/asm/mixin/gen/Accessor;", false).visitEnd();
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    @Test
    void anUnlistedAccessorOfTheConfigsPackageIsListed() {
        Map<String, byte[]> classes = new LinkedHashMap<>();
        classes.put("mod/mixin/access/Listed.class", mixin("mod/mixin/access/Listed", true, true));
        classes.put("mod/mixin/access/Unlisted.class", mixin("mod/mixin/access/Unlisted", true, true));
        classes.put("mod/mixin/access/OtherConfigs.class", mixin("mod/mixin/access/OtherConfigs", true, true));
        classes.put("mod/mixin/common/NotAnAccessor.class", mixin("mod/mixin/common/NotAnAccessor", false, false));
        classes.put("mod/other/Elsewhere.class", mixin("mod/other/Elsewhere", true, true));
        String json = "{\"package\":\"mod.mixin\",\"mixins\":[\"access.Listed\"],\"client\":[]}";
        List<String> listed = new ArrayList<>();
        String out = Forge1201Transformer.listUnlistedAccessors(json, classes, Set.of(), Set.of("mod/mixin/access/OtherConfigs"), listed);
        assertEquals(List.of("access.Unlisted"), listed);
        assertEquals(JsonParser.parseString("[\"access.Listed\",\"access.Unlisted\"]"), JsonParser.parseString(out).getAsJsonObject().get("mixins"));
        List<String> none = new ArrayList<>();
        assertSame(out, Forge1201Transformer.listUnlistedAccessors(out, classes, Set.of(), Set.of("mod/mixin/access/OtherConfigs"), none), "nothing more to list: unchanged");
        assertEquals(List.of(), none);
        assertEquals(Set.of("mod/mixin/access/Listed"), Forge1201Transformer.listedMixins(json.getBytes()));
    }
}
