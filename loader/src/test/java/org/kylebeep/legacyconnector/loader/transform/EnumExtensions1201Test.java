package org.kylebeep.legacyconnector.loader.transform;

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
    private static final String ROUND = "org/kylebeep/legacyconnector/v1_20_1/migrate/RoundCompat";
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
        assertEquals(GRASS + "\tMYMOD_ENCHANTED_FOREST\tENCHANTED_FOREST\n", new String(resources.get(EnumExtensions1201.NAMES), StandardCharsets.UTF_8),
                "the rewritten name is listed with the mod's own (what name() answered on Forge); MYMOD_FAIRIES kept its name and is not listed");
    }

    /**
     * The shape of a mod that creates its grass colour modifiers through its own static method: {@code make(name, modifier)} computes the namespaced name
     * ({@code prefix(name).toString()}) and passes it as both names; the constants are string constants only at the callers of {@code make}.
     */
    private static byte[] wrapperClass() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "mod/Grass";
        n.superName = "java/lang/Object";
        String makeDesc = "(Ljava/lang/String;L" + GRASS + "$ColorModifier;)L" + GRASS + ";";
        MethodNode make = new MethodNode(ACC_PRIVATE | ACC_STATIC, "make", makeDesc, null, null);
        make.visitVarInsn(ALOAD, 0);
        make.visitMethodInsn(INVOKESTATIC, "mod/Mod", "prefix", "(Ljava/lang/String;)Ljava/lang/String;", false);
        make.visitVarInsn(ASTORE, 0);
        make.visitVarInsn(ALOAD, 0);
        make.visitVarInsn(ALOAD, 0);
        make.visitVarInsn(ALOAD, 1);
        make.visitMethodInsn(INVOKESTATIC, ROUND, "createGrassColorModifier", GRASS_DESC, false);
        make.visitInsn(ARETURN);
        make.visitMaxs(3, 2);
        n.methods.add(make);
        MethodNode clinit = new MethodNode(ACC_STATIC, "<clinit>", "()V", null, null);
        for (String name : new String[] {"enchanted_forest", "swamp"}) {
            clinit.visitLdcInsn(name);
            clinit.visitInsn(ACONST_NULL);
            clinit.visitMethodInsn(INVOKESTATIC, "mod/Grass", "make", makeDesc, false);
            clinit.visitInsn(POP);
        }
        clinit.visitInsn(RETURN);
        clinit.visitMaxs(2, 0);
        n.methods.add(clinit);
        ClassWriter w = new ClassWriter(0);
        n.accept(w);
        return w.toByteArray();
    }

    @Test
    void createCallsThroughTheModsOwnWrapperAreDeclaredFromTheWrappersCallers() {
        byte[] original = wrapperClass();
        Map<String, byte[]> classes = new LinkedHashMap<>(Map.of("mod/Grass.class", original));
        EnumExtensions1201.Result r = EnumExtensions1201.apply(classes, "twilightforest");
        assertTrue(r.unresolved.isEmpty(), r.unresolved.toString());
        assertEquals(2, r.entries.size());
        assertEquals("TWILIGHTFOREST_enchanted_forest", r.entries.get(0).field(), "the name EnumBind derives from 'twilightforest:enchanted_forest'");
        assertEquals("\"twilightforest:enchanted_forest\"", r.entries.get(0).params().get(0), "the serialized name biome files use, known from the start");
        assertEquals("TWILIGHTFOREST_swamp", r.entries.get(1).field());
        assertEquals(original, classes.get("mod/Grass.class"), "the wrapper's code is left as it is");
    }

    private static byte[] written(ClassNode n) {
        ClassWriter w = new ClassWriter(0);
        n.accept(w);
        return w.toByteArray();
    }

    private static ClassNode empty(String name, String superName) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = name;
        n.superName = superName;
        return n;
    }

    /** {@code create(String constant, String key, int max)} hands its first text on as the constant's name and its second as the serialized one. */
    @Test
    void aWrapperWithSeveralTextsNamesTheConstantByTheOneItPassesOn() {
        String mob = "net/minecraft/world/entity/MobCategory", desc = "(Ljava/lang/String;Ljava/lang/String;I)L" + mob + ";";
        ClassNode n = empty("mod/Categories", "java/lang/Object");
        MethodNode create = new MethodNode(ACC_STATIC, "create", desc, null, null);
        create.visitVarInsn(ALOAD, 0);
        create.visitVarInsn(ALOAD, 1);
        create.visitVarInsn(ILOAD, 2);
        create.visitInsn(ICONST_0);
        create.visitInsn(ICONST_0);
        create.visitIntInsn(BIPUSH, 64);
        create.visitMethodInsn(INVOKESTATIC, ROUND, "createMobCategory", "(Ljava/lang/String;Ljava/lang/String;IZZI)L" + mob + ";", false);
        create.visitInsn(ARETURN);
        create.visitMaxs(6, 3);
        n.methods.add(create);
        MethodNode clinit = new MethodNode(ACC_STATIC, "<clinit>", "()V", null, null);
        clinit.visitLdcInsn("MYMOD_SMALL");
        clinit.visitLdcInsn("small");
        clinit.visitInsn(ICONST_5);
        clinit.visitMethodInsn(INVOKESTATIC, "mod/Categories", "create", desc, false);
        clinit.visitInsn(POP);
        clinit.visitInsn(RETURN);
        clinit.visitMaxs(3, 0);
        n.methods.add(clinit);

        EnumExtensions1201.Result r = EnumExtensions1201.apply(new LinkedHashMap<>(Map.of("mod/Categories.class", written(n))), "mymod");
        assertTrue(r.unresolved.isEmpty(), r.unresolved.toString());
        assertEquals(List.of("MYMOD_SMALL"), r.entries.stream().map(EnumExtensions1201.Entry::field).toList());
    }

    /** An item's constructor makes a rarity of its own text; a subclass passes the text through super(...), another gives it itself. */
    @Test
    void aConstructorThatMakesTheConstantIsAWrapperAndSoIsASubclassPassingItsParameterOn() {
        String rarity = "net/minecraft/world/item/Rarity", desc = "(ILjava/lang/String;)V";
        ClassNode base = empty("mod/Base", "java/lang/Object");
        MethodNode init = new MethodNode(ACC_PUBLIC, "<init>", desc, null, null);
        init.visitVarInsn(ALOAD, 0);
        init.visitMethodInsn(INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        init.visitVarInsn(ALOAD, 2);
        init.visitInsn(ACONST_NULL);
        init.visitMethodInsn(INVOKESTATIC, ROUND, "createRarityStyled", "(Ljava/lang/String;Ljava/util/function/UnaryOperator;)L" + rarity + ";", false);
        init.visitInsn(POP);
        init.visitInsn(RETURN);
        init.visitMaxs(2, 3);
        base.methods.add(init);
        ClassNode middle = empty("mod/Middle", "mod/Base");
        MethodNode pass = new MethodNode(ACC_PUBLIC, "<init>", "(Ljava/lang/String;)V", null, null);
        pass.visitVarInsn(ALOAD, 0);
        pass.visitInsn(ICONST_1);
        pass.visitVarInsn(ALOAD, 1);
        pass.visitMethodInsn(INVOKESPECIAL, "mod/Base", "<init>", desc, false);
        pass.visitInsn(RETURN);
        pass.visitMaxs(3, 2);
        middle.methods.add(pass);
        ClassNode items = empty("mod/Items", "java/lang/Object");
        MethodNode clinit = new MethodNode(ACC_STATIC, "<clinit>", "()V", null, null);
        clinit.visitTypeInsn(NEW, "mod/Middle");
        clinit.visitInsn(DUP);
        clinit.visitLdcInsn("novel");
        clinit.visitMethodInsn(INVOKESPECIAL, "mod/Middle", "<init>", "(Ljava/lang/String;)V", false);
        clinit.visitInsn(POP);
        clinit.visitTypeInsn(NEW, "mod/Base");
        clinit.visitInsn(DUP);
        clinit.visitInsn(ICONST_2);
        clinit.visitLdcInsn("paradox");
        clinit.visitMethodInsn(INVOKESPECIAL, "mod/Base", "<init>", desc, false);
        clinit.visitInsn(POP);
        clinit.visitInsn(RETURN);
        clinit.visitMaxs(4, 0);
        items.methods.add(clinit);
        Map<String, byte[]> classes = new LinkedHashMap<>();
        for (ClassNode c : List.of(items, middle, base)) classes.put(c.name + ".class", written(c));

        EnumExtensions1201.Result r = EnumExtensions1201.apply(classes, "mymod");
        assertTrue(r.unresolved.isEmpty(), r.unresolved.toString());
        assertEquals(java.util.Set.of("MYMOD_novel", "MYMOD_paradox"),
                r.entries.stream().map(EnumExtensions1201.Entry::field).collect(java.util.stream.Collectors.toSet()));
        // the mod's constructor hands the plain name to the helper: the names list leads from it to the declared constant
        assertEquals(Map.of("net/minecraft/world/item/Rarity\tMYMOD_novel", "novel", "net/minecraft/world/item/Rarity\tMYMOD_paradox", "paradox"), r.renamed);
    }

    /** {@code register("muteki", (name, count) -> new Base(count, name))}: the name reaches the constructor through the lambda. */
    @Test
    void aNameHandedToALambdaIsTheOneInTheCallThatTakesTheLambda() {
        String desc = "(ILjava/lang/String;)V", body = "(Ljava/lang/String;Ljava/lang/Integer;)Ljava/lang/Object;";
        ClassNode base = empty("mod/Base", "java/lang/Object");
        MethodNode init = new MethodNode(ACC_PUBLIC, "<init>", desc, null, null);
        init.visitVarInsn(ALOAD, 0);
        init.visitMethodInsn(INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        init.visitVarInsn(ALOAD, 2);
        init.visitInsn(ACONST_NULL);
        init.visitMethodInsn(INVOKESTATIC, ROUND, "createRarityStyled", "(Ljava/lang/String;Ljava/util/function/UnaryOperator;)Lnet/minecraft/world/item/Rarity;", false);
        init.visitInsn(POP);
        init.visitInsn(RETURN);
        init.visitMaxs(2, 3);
        base.methods.add(init);
        ClassNode items = empty("mod/Items", "java/lang/Object");
        MethodNode lambda = new MethodNode(ACC_STATIC | org.objectweb.asm.Opcodes.ACC_SYNTHETIC, "lambda$static$0", body, null, null);
        lambda.visitTypeInsn(NEW, "mod/Base");
        lambda.visitInsn(DUP);
        lambda.visitInsn(ICONST_1);
        lambda.visitVarInsn(ALOAD, 0);
        lambda.visitMethodInsn(INVOKESPECIAL, "mod/Base", "<init>", desc, false);
        lambda.visitInsn(org.objectweb.asm.Opcodes.ARETURN);
        lambda.visitMaxs(4, 2);
        items.methods.add(lambda);
        MethodNode clinit = new MethodNode(ACC_STATIC, "<clinit>", "()V", null, null);
        clinit.visitLdcInsn("muteki");
        org.objectweb.asm.Type sam = org.objectweb.asm.Type.getMethodType("(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;");
        clinit.visitInvokeDynamicInsn("apply", "()Ljava/util/function/BiFunction;", new org.objectweb.asm.Handle(org.objectweb.asm.Opcodes.H_INVOKESTATIC,
                "java/lang/invoke/LambdaMetafactory", "metafactory", "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;"
                + "Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;", false), sam,
                new org.objectweb.asm.Handle(org.objectweb.asm.Opcodes.H_INVOKESTATIC, "mod/Items", "lambda$static$0", body, false), org.objectweb.asm.Type.getMethodType(body));
        clinit.visitMethodInsn(INVOKESTATIC, "mod/Registry", "register", "(Ljava/lang/String;Ljava/util/function/BiFunction;)V", false);
        clinit.visitInsn(RETURN);
        clinit.visitMaxs(2, 0);
        items.methods.add(clinit);
        Map<String, byte[]> classes = new LinkedHashMap<>();
        for (ClassNode c : List.of(items, base)) classes.put(c.name + ".class", written(c));

        EnumExtensions1201.Result r = EnumExtensions1201.apply(classes, "mymod");
        assertTrue(r.unresolved.isEmpty(), r.unresolved.toString());
        assertEquals(List.of("MYMOD_muteki"), r.entries.stream().map(EnumExtensions1201.Entry::field).toList());
        assertEquals(Map.of("net/minecraft/world/item/Rarity\tMYMOD_muteki", "muteki"), r.renamed);
    }

    @Test
    void armPoseUsesFmlParameterProviderInsteadOfANullTransformer() {
        EnumExtensions1201.Spec spec = EnumExtensions1201.SPECS.stream()
                .filter(s -> s.name().equals("createArmPose")).findFirst().orElseThrow();
        String json = EnumExtensions1201.json(List.of(new EnumExtensions1201.Entry(
                spec.enumName(), "MYMOD_POSE", spec.ctor(), spec.params())));
        JsonObject entry = JsonParser.parseString(json).getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject();
        JsonObject parameters = entry.getAsJsonObject("parameters");
        assertEquals("org/kylebeep/legacyconnector/v1_20_1/migrate/ClientArmPoseParameters1201", parameters.get("class").getAsString());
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
        assertTrue(json.contains("\"parameters\": {\"class\": \"org/kylebeep/legacyconnector/v1_20_1/migrate/ClientArmPoseParameters1201\", \"method\": \"parameter\"}"), json);
        com.google.gson.JsonParser.parseString(json);
        // constants stay an array
        assertTrue(EnumExtensions1201.parameters(java.util.List.of("-1", "null")).equals("[-1, null]"));
    }
}
