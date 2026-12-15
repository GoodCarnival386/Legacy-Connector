package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodNode;

class EnumExtensions1201Test implements Opcodes {
    private static final String ROUND = "org/kylepitcock/legacyconnector/v1_20_1/migrate/RoundCompat";
    private static final String GRASS = "net/minecraft/world/level/biome/BiomeSpecialEffects$GrassColorModifier";
    private static final String GRASS_DESC = "(Ljava/lang/String;Ljava/lang/String;L" + GRASS + "$ColorModifier;)L" + GRASS + ";";
    private static final String MOB_DESC = "(Ljava/lang/String;Ljava/lang/String;IZZI)Lnet/minecraft/world/entity/MobCategory;";

    private static byte[] modClass() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "mod/Enums";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "<clinit>", "()V", null, null);
        m.visitLdcInsn("ENCHANTED_FOREST");
        m.visitLdcInsn("mymod:enchanted_forest");
        m.visitInsn(ACONST_NULL);
        m.visitMethodInsn(INVOKESTATIC, ROUND, "createGrassColorModifier", GRASS_DESC, false);
        m.visitInsn(POP);
        m.visitLdcInsn("MYMOD_FAIRIES");
        m.visitLdcInsn("fairies");          // not prefixed by the mod id: a placeholder name, the helper sets "fairies" at run time
        m.visitIntInsn(BIPUSH, 10);
        m.visitInsn(ICONST_1);
        m.visitInsn(ICONST_0);
        m.visitIntInsn(SIPUSH, 128);
        m.visitMethodInsn(INVOKESTATIC, ROUND, "createMobCategory", MOB_DESC, false);
        m.visitInsn(POP);
        m.visitVarInsn(ALOAD, 0);           // computed name: not declared
        m.visitLdcInsn("x");
        m.visitInsn(ACONST_NULL);
        m.visitMethodInsn(INVOKESTATIC, ROUND, "createGrassColorModifier", GRASS_DESC, false);
        m.visitInsn(POP);
        m.visitInsn(RETURN);
        m.visitMaxs(6, 1);
        n.methods.add(m);
        ClassWriter w = new ClassWriter(0);
        n.accept(w);
        return w.toByteArray();
    }

    @Test
    void createCallsBecomeDeclaredConstantsAndTheCallNamesTheDeclaredField() {
        Map<String, byte[]> classes = new LinkedHashMap<>(Map.of("mod/Enums.class", modClass()));
        Map<String, byte[]> resources = new LinkedHashMap<>();
        resources.put("META-INF/neoforge.mods.toml", "modLoader=\"javafml\"\nloaderVersion=\"[1,)\"\n[[mods]]\nmodId=\"mymod\"\nversion=\"1\"\n".getBytes(StandardCharsets.UTF_8));

        EnumExtensions1201.Result r = EnumExtensions1201.apply(classes, resources);

        assertEquals(2, r.entries.size());
        assertEquals(1, r.unresolved.size(), r.unresolved.toString());
        String toml = new String(resources.get("META-INF/neoforge.mods.toml"), StandardCharsets.UTF_8);
        assertTrue(toml.contains("[[mods]]\nenumExtensions=\"" + EnumExtensions1201.RESOURCE + "\""), toml);
        JsonArray entries = JsonParser.parseString(new String(resources.get(EnumExtensions1201.RESOURCE), StandardCharsets.UTF_8))
                .getAsJsonObject().getAsJsonArray("entries");
        JsonObject grass = entries.get(0).getAsJsonObject();
        assertEquals(GRASS, grass.get("enum").getAsString(), "FML takes the internal name (EnumPrototype.isValidClassDescriptor splits on / and checks identifiers)");
        assertEquals("MYMOD_ENCHANTED_FOREST", grass.get("name").getAsString());
        assertEquals("mymod:enchanted_forest", grass.getAsJsonArray("parameters").get(0).getAsString(), "the mod's own serialized name, prefixed already");
        assertTrue(grass.getAsJsonArray("parameters").get(1).isJsonNull());
        JsonObject mob = entries.get(1).getAsJsonObject();
        assertEquals("MYMOD_FAIRIES", mob.get("name").getAsString(), "a name that starts with the mod id stays");
        assertEquals("mymod:mymod_fairies", mob.getAsJsonArray("parameters").get(0).getAsString());
        assertEquals("(Ljava/lang/String;IZZI)V", mob.get("constructor").getAsString());

        ClassNode out = new ClassNode();
        new ClassReader(classes.get("mod/Enums.class")).accept(out, 0);
        List<Object> constants = new ArrayList<>();
        for (AbstractInsnNode in : out.methods.get(0).instructions) if (in instanceof LdcInsnNode l) constants.add(l.cst);
        assertTrue(constants.contains("MYMOD_ENCHANTED_FOREST"), "the call asks for the declared field: " + constants);
        assertFalse(constants.contains("ENCHANTED_FOREST"));
    }

    @Test
    void armPoseUsesFmlParameterProviderInsteadOfANullTransformer() {
        EnumExtensions1201.Spec spec = EnumExtensions1201.SPECS.stream()
                .filter(s -> s.name().equals("createArmPose")).findFirst().orElseThrow();
        String json = EnumExtensions1201.json(List.of(new EnumExtensions1201.Entry(
                spec.enumName(), "MYMOD_POSE", spec.ctor(), spec.params())));
        JsonObject entry = JsonParser.parseString(json).getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject();
        JsonObject parameters = entry.getAsJsonObject("parameters");
        assertEquals("org/kylepitcock/legacyconnector/v1_20_1/migrate/ClientArmPoseParameters1201", parameters.get("class").getAsString());
        assertEquals("parameter", parameters.get("method").getAsString());
    }

    @Test
    void fieldNamesFollowNeoForgesPrefixRule() {
        assertEquals("TWILIGHTFOREST_ENCHANTED", EnumExtensions1201.fieldName("twilightforest", "ENCHANTED"));
        assertEquals("TwilightForest_X", EnumExtensions1201.fieldName("twilightforest", "TwilightForest_X"));
        assertEquals("MY_MOD_A_B", EnumExtensions1201.fieldName("my_mod", "A-B"));
    }

    @Test
    void aJarWithoutCreateCallsIsLeftAlone() {
        Map<String, byte[]> resources = new LinkedHashMap<>(Map.of("META-INF/neoforge.mods.toml", "[[mods]]\nmodId=\"a\"\n".getBytes(StandardCharsets.UTF_8)));
        assertTrue(EnumExtensions1201.apply(new LinkedHashMap<>(), resources).entries.isEmpty());
        assertFalse(resources.containsKey(EnumExtensions1201.RESOURCE));
    }

    /** NeoForge's ArmPose constructor refuses null: its declaration takes the arguments from the layer's placeholder method instead of constants. */
    @Test
    void anArmPoseIsDeclaredWithAPlaceholderMethod() {
        EnumExtensions1201.Spec spec = EnumExtensions1201.SPECS.stream().filter(s -> s.name().equals("createArmPose")).findFirst().orElseThrow();
        String json = EnumExtensions1201.json(java.util.List.of(new EnumExtensions1201.Entry(spec.enumName(), "A_POSE", spec.ctor(), spec.params())));
        assertTrue(json.contains("\"parameters\": {\"class\": \"org/kylepitcock/legacyconnector/v1_20_1/migrate/ClientArmPoseParameters1201\", \"method\": \"parameter\"}"), json);
        com.google.gson.JsonParser.parseString(json);
        // constants stay an array
        assertTrue(EnumExtensions1201.parameters(java.util.List.of("-1", "null")).equals("[-1, null]"));
    }
}
