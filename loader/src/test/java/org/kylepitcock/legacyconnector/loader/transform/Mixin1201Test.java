package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** Mixin handling of the 1.20.1 translation: names in annotation strings, relaxed requirements, dropped mixins, harmless configs. */
class Mixin1201Test implements Opcodes {
    private static ClassNode mixin(String name, String target) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = name;
        n.superName = "java/lang/Object";
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        return n;
    }

    private static AnnotationNode inject(MethodNode m, String desc, String method, String at, int require) {
        AnnotationNode a = new AnnotationNode(desc);
        AnnotationNode atNode = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        atNode.values = new ArrayList<>(List.of("value", "INVOKE", "target", at));
        a.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(method)), "at", new ArrayList<Object>(List.of(atNode)), "require", require));
        if (m.invisibleAnnotations == null) m.invisibleAnnotations = new ArrayList<>();
        m.invisibleAnnotations.add(a);
        return a;
    }

    @Test
    void aStaticAccessorOfARemovedConstantCallsTheHelperWithItsOwnReturnType() {
        // Cumulus: @Accessor("TEXTURE_LOCATION") static ResourceLocation getTextureLocation() { throw new AssertionError(); } on TabButton
        ClassNode n = mixin("m/TabButtonAccessor", "net/minecraft/client/gui/components/TabButton");
        n.access |= ACC_INTERFACE | ACC_ABSTRACT;
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "m$getTextureLocation", "()Lnet/minecraft/resources/ResourceLocation;", null, null);
        m.visitTypeInsn(NEW, "java/lang/AssertionError");
        m.visitInsn(DUP);
        m.visitMethodInsn(INVOKESPECIAL, "java/lang/AssertionError", "<init>", "()V", false);
        m.visitInsn(ATHROW);
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Accessor;");
        a.values = new ArrayList<>(List.of("value", "TEXTURE_LOCATION"));
        m.invisibleAnnotations = new ArrayList<>(List.of(a));
        n.methods.add(m);
        Mixin1201.Stats st = new Mixin1201.Stats();
        assertTrue(Mixin1201.standInRemovedStaticMember(m, "net/minecraft/client/gui/components/TabButton", n.name, st));
        org.objectweb.asm.tree.MethodInsnNode call = null;
        for (var in : m.instructions) if (in instanceof org.objectweb.asm.tree.MethodInsnNode c) call = c;
        assertEquals("org/kylepitcock/legacyconnector/v1_20_1/migrate/MiscCompat", call.owner);
        assertEquals("tabButtonTexture", call.name);
        assertEquals("()Lnet/minecraft/resources/ResourceLocation;", call.desc);
        assertTrue(m.invisibleAnnotations.isEmpty(), "the accessor annotation is gone");
    }

    @Test
    void aStaticSetterAccessorOfASettableRemovedConstantCallsTheSetHelper() {
        // Cumulus: @Accessor("TEXTURE_LOCATION") static void setTextureLocation(ResourceLocation) on TabButton (a menu theme's tab sheet)
        ClassNode n = mixin("m/TabButtonAccessor", "net/minecraft/client/gui/components/TabButton");
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "m$setTextureLocation", "(Lnet/minecraft/resources/ResourceLocation;)V", null, null);
        m.visitInsn(ACONST_NULL);
        m.visitInsn(ATHROW);
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Accessor;");
        a.values = new ArrayList<>(List.of("value", "TEXTURE_LOCATION"));
        m.invisibleAnnotations = new ArrayList<>(List.of(a));
        n.methods.add(m);
        assertTrue(Mixin1201.standInRemovedStaticMember(m, "net/minecraft/client/gui/components/TabButton", n.name, new Mixin1201.Stats()));
        org.objectweb.asm.tree.MethodInsnNode call = null;
        for (var in : m.instructions) if (in instanceof org.objectweb.asm.tree.MethodInsnNode c) call = c;
        assertEquals("setTabButtonTexture", call.name);
        assertEquals("(Lnet/minecraft/resources/ResourceLocation;)V", call.desc);

        // a setter of a constant without a set helper is left alone
        MethodNode other = new MethodNode(ACC_PUBLIC | ACC_STATIC, "m$setCriteria", "(Ljava/util/Map;)V", null, null);
        other.visitInsn(RETURN);
        AnnotationNode b = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Accessor;");
        b.values = new ArrayList<>(List.of("value", "CRITERIA"));
        other.invisibleAnnotations = new ArrayList<>(List.of(b));
        assertFalse(Mixin1201.standInRemovedStaticMember(other, "net/minecraft/advancements/CriteriaTriggers", n.name, new Mixin1201.Stats()));
    }

    @Test
    void theRealmsOptionsBackgroundSetterCallsItsSetHelper() {
        // Cumulus: @Accessor("OPTIONS_BACKGROUND") static void cumulus$setOptionsBackground(ResourceLocation) on RealmsPlayerScreen (removed in 1.21.1)
        String screen = "com/mojang/realmsclient/gui/screens/RealmsPlayerScreen";
        ClassNode n = mixin("m/RealmsPlayerScreenAccessor", screen);
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "cumulus$setOptionsBackground", "(Lnet/minecraft/resources/ResourceLocation;)V", null, null);
        m.visitInsn(ACONST_NULL);
        m.visitInsn(ATHROW);
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Accessor;");
        a.values = new ArrayList<>(List.of("value", "OPTIONS_BACKGROUND"));
        m.invisibleAnnotations = new ArrayList<>(List.of(a));
        n.methods.add(m);
        assertTrue(Mixin1201.standInRemovedStaticMember(m, screen, n.name, new Mixin1201.Stats()));
        org.objectweb.asm.tree.MethodInsnNode call = null;
        for (var in : m.instructions) if (in instanceof org.objectweb.asm.tree.MethodInsnNode c) call = c;
        assertEquals("setRealmsOptionsBackground", call.name);
        assertEquals("(Lnet/minecraft/resources/ResourceLocation;)V", call.desc);
    }

    @Test
    void srgAndRenamedNamesInAnnotationsAreMoved() {
        ClassNode n = mixin("m/FooMixin", "net/minecraft/world/level/chunk/status/ChunkStatus");
        MethodNode m = new MethodNode(ACC_PRIVATE, "handler", "()V", null, null);
        n.methods.add(m);
        // an SRG method name, a renamed class in the @At owner, and a member of the renames table
        AnnotationNode a = inject(m, "Lorg/spongepowered/asm/mixin/injection/Inject;", "m_6075_(Lnet/minecraft/core/BlockSource;)V",
                "Lnet/minecraft/world/level/chunk/ChunkStatus;foo()V", 1);
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of("m_6075_", "tick"), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        List<?> methods = (List<?>) a.values.get(1);
        assertEquals("tick(Lnet/minecraft/core/dispenser/BlockSource;)V", methods.get(0));
        AnnotationNode at = (AnnotationNode) ((List<?>) a.values.get(3)).get(0);
        assertEquals("Lnet/minecraft/world/level/chunk/status/ChunkStatus;foo()V", at.values.get(3));
        assertEquals(0, a.values.get(5), "require is relaxed");
        assertEquals(1, st.requireRemoved);
    }

    @Test
    void failHardLocalCaptureBecomesFailSoft() {
        ClassNode n = mixin("m/SkelMixin", "net/minecraft/world/entity/monster/AbstractSkeleton");
        MethodNode m = new MethodNode(ACC_PRIVATE, "handler", "()V", null, null);
        n.methods.add(m);
        AnnotationNode a = inject(m, "Lorg/spongepowered/asm/mixin/injection/Inject;", "performRangedAttack", "Lfoo;bar()V", 1);
        String cap = "Lorg/spongepowered/asm/mixin/injection/callback/LocalCapture;";
        a.values.add("locals");
        a.values.add(new String[] {cap, "CAPTURE_FAILHARD"});
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        assertEquals("CAPTURE_FAILSOFT", ((String[]) a.values.get(7))[1]);
        assertEquals(1, st.localsRelaxed);
    }

    @Test
    void unusedShadowOfAGoneMemberDoesNotCostTheMixin() {
        ClassNode n = mixin("m/RegionMixin", "net/minecraft/server/level/WorldGenRegion");
        org.objectweb.asm.tree.FieldNode leftOver = new org.objectweb.asm.tree.FieldNode(ACC_PRIVATE, "cache", "Ljava/util/List;", null, null);
        leftOver.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        n.fields.add(leftOver);
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        assertEquals(Set.of(), st.droppedClasses);
        assertEquals(1, st.unusedShadowsRemoved);
        assertEquals(0, n.fields.size());
    }

    @Test
    void injectorUsingAGoneShadowGoesAloneAndTheOthersStay() {
        ClassNode n = mixin("m/RegionMixin", "net/minecraft/server/level/WorldGenRegion");
        org.objectweb.asm.tree.FieldNode gone = new org.objectweb.asm.tree.FieldNode(ACC_PRIVATE, "goneField", "Ljava/util/List;", null, null);
        gone.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        n.fields.add(gone);
        MethodNode user = new MethodNode(ACC_PRIVATE, "usesCache", "()V", null, null);
        inject(user, "Lorg/spongepowered/asm/mixin/injection/Inject;", "getChunk", "Lfoo;bar()V", 1);
        user.instructions.add(new org.objectweb.asm.tree.VarInsnNode(ALOAD, 0));
        user.instructions.add(new org.objectweb.asm.tree.FieldInsnNode(GETFIELD, n.name, "goneField", "Ljava/util/List;"));
        MethodNode other = new MethodNode(ACC_PRIVATE, "other", "()V", null, null);
        n.methods.add(user);
        n.methods.add(other);
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        assertEquals(Set.of(), st.droppedClasses);
        assertEquals(List.of("other"), n.methods.stream().map(m -> m.name).toList());
        assertEquals(1, st.repair.dropped);
    }

    @Test
    void uniqueHelperOfAGoneShadowGoesWithItsHandlerAndPlainMethodsAnswerADefault() {
        ClassNode n = mixin("m/RegionMixin", "net/minecraft/server/level/WorldGenRegion");
        org.objectweb.asm.tree.FieldNode gone = new org.objectweb.asm.tree.FieldNode(ACC_PRIVATE, "goneField", "Ljava/util/List;", null, null);
        gone.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        n.fields.add(gone);
        MethodNode helper = new MethodNode(ACC_PRIVATE, "helper", "()V", null, null);
        helper.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Unique;")));
        helper.instructions.add(new org.objectweb.asm.tree.VarInsnNode(ALOAD, 0));
        helper.instructions.add(new org.objectweb.asm.tree.FieldInsnNode(GETFIELD, n.name, "goneField", "Ljava/util/List;"));
        helper.instructions.add(new org.objectweb.asm.tree.InsnNode(POP));
        helper.instructions.add(new org.objectweb.asm.tree.InsnNode(RETURN));
        MethodNode handler = new MethodNode(ACC_PRIVATE, "handler", "()V", null, null);
        inject(handler, "Lorg/spongepowered/asm/mixin/injection/Inject;", "getChunk", "Lfoo;bar()V", 1);
        handler.instructions.add(new org.objectweb.asm.tree.VarInsnNode(ALOAD, 0));
        handler.instructions.add(new org.objectweb.asm.tree.MethodInsnNode(INVOKEVIRTUAL, n.name, "helper", "()V", false));
        handler.instructions.add(new org.objectweb.asm.tree.InsnNode(RETURN));
        MethodNode other = new MethodNode(ACC_PRIVATE, "other", "()V", null, null);
        n.methods.add(helper);
        n.methods.add(handler);
        n.methods.add(other);
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        assertEquals(Set.of(), st.droppedClasses);
        assertEquals(List.of("other"), n.methods.stream().map(m -> m.name).toList());
    }

    @Test
    void mixinWithMissingMinecraftTargetIsDropped() {
        ClassNode gone = mixin("m/GoneMixin", "net/minecraft/world/item/alchemy/PotionUtils");
        ClassNode there = mixin("m/ThereMixin", "net/minecraft/world/item/ItemStack");
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        Mixin1201.apply(gone, Map.of(), h, Mc1201Tables.get(), st);
        Mixin1201.apply(there, Map.of(), h, Mc1201Tables.get(), st);
        assertEquals(Set.of("m/GoneMixin"), st.droppedClasses);
        assertEquals(2, st.mixinClasses);
    }

    @Test
    void configIsNotRequiredAndDropsTheMissingMixins() {
        String json = "{\"required\":true,\"package\":\"m\",\"plugin\":\"example.MixinPlugin\",\"refmap\":\"x.refmap.json\",\"compatibilityLevel\":\"JAVA_17\",\"mixins\":[\"GoneMixin\",\"ThereMixin\"],\"client\":[\"sub.ClientMixin\"],\"injectors\":{\"defaultRequire\":1}}";
        List<String> notes = new ArrayList<>();
        String out = Mixin1201.config(json, Set.of("m/GoneMixin"), notes);
        JsonObject o = JsonParser.parseString(out).getAsJsonObject();
        assertFalse(o.get("required").getAsBoolean());
        assertFalse(o.has("refmap"));
        assertEquals("example.MixinPlugin", o.get("plugin").getAsString(), "conditional optional-integration gates must survive config normalization");
        assertEquals("JAVA_17", o.get("compatibilityLevel").getAsString());
        assertEquals(0, o.getAsJsonObject("injectors").get("defaultRequire").getAsInt());
        assertEquals(1, o.getAsJsonArray("mixins").size());
        assertEquals("ThereMixin", o.getAsJsonArray("mixins").get(0).getAsString());
        assertEquals(1, o.getAsJsonArray("client").size());
        assertEquals(1, notes.size());
    }

    @Test
    void invokerOfAMethodThe121ShapeLacksCallsTheTableHelper() {
        String mgr = "net/minecraft/world/item/crafting/RecipeManager";
        String type = "Lnet/minecraft/world/item/crafting/RecipeType;";
        ClassNode n = mixin("m/RecipeManagerAccessor", mgr);
        n.access = ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT;
        MethodNode invoker = new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, "botania_getAll", "(" + type + ")Ljava/util/Map;", null, null);
        AnnotationNode inv = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Invoker;");
        inv.values = new ArrayList<>(List.of("value", "byType"));
        invoker.invisibleAnnotations = new ArrayList<>(List.of(inv));
        n.methods.add(invoker);
        ClassNode caller = new ClassNode();
        caller.version = V17; caller.access = ACC_PUBLIC; caller.name = "m/Caller"; caller.superName = "java/lang/Object";
        MethodNode use = new MethodNode(ACC_PUBLIC | ACC_STATIC, "use", "(L" + mgr + ";" + type + ")Ljava/util/Map;", null, null);
        use.visitVarInsn(ALOAD, 0);
        use.visitTypeInsn(CHECKCAST, "m/RecipeManagerAccessor");
        use.visitVarInsn(ALOAD, 1);
        use.visitMethodInsn(INVOKEINTERFACE, "m/RecipeManagerAccessor", "botania_getAll", "(" + type + ")Ljava/util/Map;", true);
        use.visitInsn(ARETURN);
        use.visitMaxs(2, 2);
        caller.methods.add(use);
        Mixin1201.Stats st = new Mixin1201.Stats();

        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        Mixin1201.redirectStandIns(List.of(n, caller), st);

        assertTrue(st.droppedClasses.contains("m/RecipeManagerAccessor"), "the interface keeps no annotation: out of the config");
        boolean helper = false;
        for (var in : use.instructions) {
            assertFalse(in instanceof org.objectweb.asm.tree.TypeInsnNode, "the cast to the stood-in interface goes");
            if (in instanceof org.objectweb.asm.tree.MethodInsnNode mi && mi.getOpcode() == INVOKESTATIC && mi.name.equals("byType")
                    && mi.desc.equals("(L" + mgr + ";" + type + ")Ljava/util/Map;")) helper = true;
        }
        assertTrue(helper, "the call site calls the call table's helper with the receiver first");
    }

    /** An instance {@code @Invoker} of a method that was static in 1.20.1 (an {@code @static} row): the call drops the receiver and calls the helper. */
    @Test
    void instanceInvokerOfAStaticMethodCallsTheHelperWithoutTheReceiver() {
        String brewing = "net/minecraft/world/item/alchemy/PotionBrewing";
        String potion = "Lnet/minecraft/world/item/alchemy/Potion;";
        String desc = "(" + potion + "Lnet/minecraft/world/item/Item;" + potion + ")V";
        ClassNode n = mixin("m/BrewingAccessor", brewing);
        n.access = ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT;
        MethodNode invoker = new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, "callAddMix", desc, null, null);
        invoker.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Invoker;")));
        n.methods.add(invoker);
        ClassNode caller = new ClassNode();
        caller.version = V17; caller.access = ACC_PUBLIC; caller.name = "m/Brewer"; caller.superName = "java/lang/Object";
        MethodNode use = new MethodNode(ACC_PUBLIC | ACC_STATIC, "use", "(L" + brewing + ";" + potion + "Lnet/minecraft/world/item/Item;" + potion + ")V", null, null);
        use.visitVarInsn(ALOAD, 0);
        use.visitTypeInsn(CHECKCAST, "m/BrewingAccessor");
        use.visitVarInsn(ALOAD, 1);
        use.visitVarInsn(ALOAD, 2);
        use.visitVarInsn(ALOAD, 3);
        use.visitMethodInsn(INVOKEINTERFACE, "m/BrewingAccessor", "callAddMix", desc, true);
        use.visitInsn(RETURN);
        use.visitMaxs(4, 4);
        caller.methods.add(use);
        Mixin1201.Stats st = new Mixin1201.Stats();

        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        Mixin1201.redirectStandIns(List.of(n, caller), st);

        assertTrue(st.staticInvokers.containsKey("m/BrewingAccessor.callAddMix" + desc), "taken as an invoker of a static method");
        assertFalse(st.instanceStandIns.containsKey("m/BrewingAccessor.callAddMix" + desc), "not as an instance invoker (no receiver-first helper exists)");
        MethodNode bridge = caller.methods.stream().filter(m -> m.name.equals("lc$staticInvoker$callAddMix")).findFirst().orElseThrow();
        assertEquals("(Ljava/lang/Object;" + desc.substring(1), bridge.desc);
        boolean helper = false;
        for (var in : bridge.instructions) {
            if (in instanceof org.objectweb.asm.tree.MethodInsnNode mi && mi.getOpcode() == INVOKESTATIC && mi.name.equals("addPotionMix") && mi.desc.equals(desc)) helper = true;
        }
        assertTrue(helper, "the bridge calls the helper with the invoker's own arguments");
    }

    /**
     * An instance {@code @Invoker} of a protected method whose last parameter 1.21.1 dropped (a bridge row mapping old parameters by position): the
     * invoker takes the 1.21.1 descriptor, so Mixin finds the target, and the call passes the kept arguments through a bridge of the caller.
     */
    @Test
    void anInvokerOfABridgedMethodTakesThe1211ShapeAndItsCallsDropTheGoneArgument() {
        String geometry = "net/neoforged/neoforge/client/model/geometry/SimpleUnbakedGeometry";
        String head = "(Lnet/neoforged/neoforge/client/model/geometry/IGeometryBakingContext;Lnet/neoforged/neoforge/client/model/IModelBuilder;"
                + "Lnet/minecraft/client/resources/model/ModelBaker;Ljava/util/function/Function;Lnet/minecraft/client/resources/model/ModelState;";
        String oldDesc = head + "Lnet/minecraft/resources/ResourceLocation;)V";
        String newDesc = head + ")V";
        ClassNode n = mixin("m/ElementsAccess", geometry);
        n.access = ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT;
        MethodNode invoker = new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, "callAddQuads", oldDesc, "(Lsome/Generic<*>;)V", null);
        invoker.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Invoker;")));
        n.methods.add(invoker);
        ClassNode caller = new ClassNode();
        caller.version = V17; caller.access = ACC_PUBLIC; caller.name = "m/Geometry"; caller.superName = "java/lang/Object";
        MethodNode use = new MethodNode(ACC_PUBLIC | ACC_STATIC, "use", "(Lm/ElementsAccess;" + oldDesc.substring(1), null, null);
        for (int i = 0; i <= 6; i++) use.visitVarInsn(ALOAD, i);
        use.visitMethodInsn(INVOKEINTERFACE, "m/ElementsAccess", "callAddQuads", oldDesc, true);
        use.visitInsn(RETURN);
        use.visitMaxs(7, 7);
        caller.methods.add(use);
        Mixin1201.Stats st = new Mixin1201.Stats();

        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        Mixin1201.redirectStandIns(List.of(n, caller), st);

        assertEquals(newDesc, invoker.desc, "the invoker has the 1.21.1 descriptor");
        assertNull(invoker.signature);
        assertTrue(n.methods.contains(invoker), "the invoker stays for Mixin to apply");
        MethodNode bridge = caller.methods.stream().filter(m -> m.name.equals("lc$reshapedInvoker$callAddQuads")).findFirst().orElseThrow();
        assertEquals("(Lm/ElementsAccess;" + oldDesc.substring(1), bridge.desc);
        int loads = 0;
        boolean calls = false;
        for (var in : bridge.instructions) {
            if (in instanceof org.objectweb.asm.tree.VarInsnNode) loads++;
            if (in instanceof org.objectweb.asm.tree.MethodInsnNode mi && mi.getOpcode() == INVOKEINTERFACE && mi.desc.equals(newDesc)) calls = true;
        }
        assertEquals(6, loads, "the receiver and the five kept arguments");
        assertTrue(calls, "the bridge calls the invoker with the 1.21.1 descriptor");
        var call = (org.objectweb.asm.tree.MethodInsnNode) java.util.Arrays.stream(use.instructions.toArray()).filter(i -> i instanceof org.objectweb.asm.tree.MethodInsnNode).findFirst().orElseThrow();
        assertEquals(INVOKESTATIC, call.getOpcode());
        assertEquals("lc$reshapedInvoker$callAddQuads", call.name);
    }

    @Test
    void invokerAndAccessorSelectorsAreRemappedInsideMethodAnnotations() {
        ClassNode n = mixin("m/InvokerMixin", "net/minecraft/world/entity/Entity");
        MethodNode invoker = new MethodNode(ACC_PUBLIC, "invokeTick", "()V", null, null);
        AnnotationNode invokerAnnotation = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Invoker;");
        invokerAnnotation.values = new ArrayList<>(List.of("value", "m_6075_"));
        invoker.invisibleAnnotations = new ArrayList<>(List.of(invokerAnnotation));
        MethodNode accessor = new MethodNode(ACC_PUBLIC, "getLegacyField", "()I", null, null);
        AnnotationNode accessorAnnotation = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Accessor;");
        accessorAnnotation.values = new ArrayList<>(List.of("value", "f_12345_"));
        accessor.invisibleAnnotations = new ArrayList<>(List.of(accessorAnnotation));
        n.methods.add(invoker);
        n.methods.add(accessor);

        Mixin1201.apply(n, Map.of("m_6075_", "tick", "f_12345_", "tickCount"),
                new Mc1201Hierarchy(), Mc1201Tables.get(), new Mixin1201.Stats());

        assertEquals("tick", invokerAnnotation.values.get(1));
        assertEquals("tickCount", accessorAnnotation.values.get(1));
    }

    @Test
    void mixinExtrasWrapOperationTargetIsRemappedAndRequirementRelaxed() {
        ClassNode n = mixin("m/WrapMixin", "net/minecraft/world/entity/Entity");
        MethodNode handler = new MethodNode(ACC_PRIVATE, "wrapTick", "()V", null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "INVOKE", "target", "Lnet/minecraft/world/entity/Entity;m_6075_()V"));
        AnnotationNode wrap = new AnnotationNode("Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;");
        wrap.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of("m_6075_")), "at", new ArrayList<Object>(List.of(at)), "require", 1));
        handler.invisibleAnnotations = new ArrayList<>(List.of(wrap));
        n.methods.add(handler);

        Mixin1201.Stats stats = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of("m_6075_", "tick"), new Mc1201Hierarchy(), Mc1201Tables.get(), stats);

        assertEquals("tick", ((List<?>) wrap.values.get(1)).get(0));
        assertEquals(0, wrap.values.get(5));
        assertEquals("Lnet/minecraft/world/entity/Entity;tick()V", at.values.get(3));
        assertEquals(1, stats.requireRemoved);
    }

    @Test
    void chatRenderInjectionKeepsItsOriginalBodyBehindAnAdapter() {
        String args = "Lnet/minecraft/client/gui/GuiGraphics;III";
        String callback = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
        String original = "(" + args + callback + ")V";
        String injectType = "Lorg/spongepowered/asm/mixin/injection/Inject;";
        ClassNode chat = mixin("test/Chat", "net/minecraft/client/gui/components/ChatComponent");
        ClassNode other = mixin("test/Other", "net/minecraft/client/gui/Gui");
        for (ClassNode node : List.of(chat, other)) {
            MethodNode handler = new MethodNode(ACC_PRIVATE, "onRender", original, null, null);
            node.methods.add(handler);
            AnnotationNode annotation = inject(handler, injectType, "render", "", 0);
            ((AnnotationNode) ((List<?>) annotation.values.get(3)).getFirst()).values = List.of("value", "HEAD");
            Mixin1201.apply(node, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), new Mixin1201.Stats());
        }
        // only ChatComponent gets an adapter (the other target is left to the generic injection repair)
        assertTrue(other.methods.stream().noneMatch(m -> m.name.startsWith("legacyconnector$chat$")));
        assertEquals(2, chat.methods.size());
        MethodNode old = chat.methods.getFirst(), adapter = chat.methods.getLast();
        assertEquals(original, old.desc);
        assertTrue(old.invisibleAnnotations.isEmpty());
        assertEquals("(" + args + "Z" + callback + ")V", adapter.desc);
        assertEquals(List.of("render(" + args + "Z)V"), adapter.invisibleAnnotations.getFirst().values.get(1));
        var call = (org.objectweb.asm.tree.MethodInsnNode) adapter.instructions.getLast().getPrevious();
        assertEquals(old.name, call.name);
        assertEquals(old.desc, call.desc);
    }

    @Test
    void accessorsOfARetypedFieldGoToItsHelpersAndTheInterfaceLeavesItsConfig() {
        // LootPool.entries: LootPoolEntryContainer[] in 1.20.1, a List in 1.21.1; mc-calls.tsv has its $get$ / $set$ rows (Round6Compat)
        String pool = "net/minecraft/world/level/storage/loot/LootPool";
        String array = "[Lnet/minecraft/world/level/storage/loot/entries/LootPoolEntryContainer;";
        ClassNode accessor = mixin("m/LootPoolAccessor", pool);
        accessor.access = ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT;
        MethodNode get = new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, "getEntries", "()" + array, null, null);
        AnnotationNode getAcc = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Accessor;");
        getAcc.values = new ArrayList<>(List.of("value", "entries"));
        get.invisibleAnnotations = new ArrayList<>(List.of(getAcc));
        MethodNode set = new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, "setEntries", "(" + array + ")V", null, null);
        set.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Accessor;"), new AnnotationNode("Lorg/spongepowered/asm/mixin/Mutable;")));
        accessor.methods.add(get);
        accessor.methods.add(set);
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(accessor, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        assertEquals(Set.of("m/LootPoolAccessor"), st.droppedClasses, "an interface with no accessor left is out of its config");
        assertTrue(accessor.methods.isEmpty());
        assertTrue(accessor.invisibleAnnotations.stream().noneMatch(a -> a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")));

        // caller: ((LootPoolAccessor) pool).setEntries(((LootPoolAccessor) pool).getEntries())
        ClassNode caller = new ClassNode();
        caller.name = "m/Events";
        MethodNode m = new MethodNode(ACC_STATIC, "onLoad", "(Ljava/lang/Object;)V", null, null);
        m.instructions.add(new org.objectweb.asm.tree.VarInsnNode(ALOAD, 0));
        m.instructions.add(new org.objectweb.asm.tree.TypeInsnNode(CHECKCAST, "m/LootPoolAccessor"));
        m.instructions.add(new org.objectweb.asm.tree.VarInsnNode(ALOAD, 0));
        m.instructions.add(new org.objectweb.asm.tree.TypeInsnNode(CHECKCAST, "m/LootPoolAccessor"));
        m.instructions.add(new org.objectweb.asm.tree.MethodInsnNode(INVOKEINTERFACE, "m/LootPoolAccessor", "getEntries", "()" + array, true));
        m.instructions.add(new org.objectweb.asm.tree.MethodInsnNode(INVOKEINTERFACE, "m/LootPoolAccessor", "setEntries", "(" + array + ")V", true));
        m.instructions.add(new org.objectweb.asm.tree.InsnNode(RETURN));
        caller.methods.add(m);
        assertTrue(Mixin1201.redirectStandIns(List.of(caller), st) >= 2);
        List<String> code = new ArrayList<>();
        for (var in : m.instructions) {
            if (in instanceof org.objectweb.asm.tree.TypeInsnNode t) code.add("cast " + t.desc);
            else if (in instanceof org.objectweb.asm.tree.MethodInsnNode mi) code.add((mi.getOpcode() == INVOKESTATIC ? "static " : "call ") + mi.owner.substring(mi.owner.lastIndexOf('/') + 1) + "." + mi.name);
        }
        assertTrue(code.stream().noneMatch(c -> c.contains("LootPoolAccessor")), "nothing may load the interface: " + code);
        // LootPool.entries is also a REMOVED_INSTANCE_FIELDS entry, whose helpers take the instance as Object (no cast) and run first
        assertEquals(List.of("static Round6Compat.lootPoolEntries", "static Round6Compat.setLootPoolEntries"), code);
    }

    /** Create's {@code @Accessor("concrete") BlockState create$getConcrete()}: the field is a Block in 1.21.1; the call goes to the helper (its default state). */
    @Test
    void theConcretePowderAccessorReadsTheSolidStateFromTheBlock() {
        String powder = "net/minecraft/world/level/block/ConcretePowderBlock";
        String state = "Lnet/minecraft/world/level/block/state/BlockState;";
        ClassNode accessor = mixin("m/ConcretePowderBlockAccessor", powder);
        accessor.access = ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT;
        MethodNode get = new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, "create$getConcrete", "()" + state, null, null);
        AnnotationNode acc = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Accessor;");
        acc.values = new ArrayList<>(List.of("value", "concrete"));
        get.invisibleAnnotations = new ArrayList<>(List.of(acc));
        accessor.methods.add(get);
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(accessor, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);

        ClassNode caller = new ClassNode();
        caller.name = "m/Washing";
        MethodNode m = new MethodNode(ACC_STATIC, "solid", "(Ljava/lang/Object;)" + state, null, null);
        m.instructions.add(new org.objectweb.asm.tree.VarInsnNode(ALOAD, 0));
        m.instructions.add(new org.objectweb.asm.tree.TypeInsnNode(CHECKCAST, "m/ConcretePowderBlockAccessor"));
        m.instructions.add(new org.objectweb.asm.tree.MethodInsnNode(INVOKEINTERFACE, "m/ConcretePowderBlockAccessor", "create$getConcrete", "()" + state, true));
        m.instructions.add(new org.objectweb.asm.tree.InsnNode(ARETURN));
        caller.methods.add(m);
        Mixin1201.redirectStandIns(List.of(caller), st);
        org.objectweb.asm.tree.MethodInsnNode call = null;
        for (var in : m.instructions) if (in instanceof org.objectweb.asm.tree.MethodInsnNode c) call = c;
        assertEquals("concretePowderSolid", call.name);
        assertEquals("(L" + powder + ";)" + state, call.desc);
    }

    @Test
    void nonMixinJsonIsLeftAlone() {
        String json = "{\"package\":\"x\",\"name\":\"y\"}";
        assertEquals(json, Mixin1201.config(json, Set.of(), null));
        assertTrue(Mixin1201.isMixin(mixin("m/A", "java/lang/Object")));
    }
    /**
     * An accessor interface of ArmorItem whose members 1.21.1 removed or retyped (the static UUID map, the instance modifier multimap with getter and setter):
     * it leaves its config, and the calls go to the helpers (a class of a mixin package that no config lists cannot be loaded).
     */
    @Test
    void armorAccessorOfRemovedMembersBecomesHelperCalls() {
        ClassNode n = mixin("m/mixin/ArmorAccessor", "net/minecraft/world/item/ArmorItem");
        n.access = ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT;
        MethodNode uuids = new MethodNode(ACC_PUBLIC | ACC_STATIC, "m$uuids", "()Ljava/util/EnumMap;", null, null);
        uuids.instructions.add(new org.objectweb.asm.tree.InsnNode(ACONST_NULL));
        uuids.instructions.add(new org.objectweb.asm.tree.InsnNode(ARETURN));
        // as compiled: the accessor annotation is visible, a JetBrains @NotNull stays behind (it must not keep the interface in the config)
        uuids.visibleAnnotations = new ArrayList<>(List.of(accessor("ARMOR_MODIFIER_UUID_PER_TYPE")));
        uuids.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/jetbrains/annotations/NotNull;")));
        MethodNode get = new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, "m$getMods", "()Lcom/google/common/collect/Multimap;", null, null);
        get.invisibleAnnotations = new ArrayList<>(List.of(accessor("defaultModifiers")));
        MethodNode set = new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, "m$setMods", "(Lcom/google/common/collect/Multimap;)V", null, null);
        set.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Mutable;"), accessor("defaultModifiers")));
        n.methods.addAll(List.of(uuids, get, set));

        ClassNode user = new ClassNode();
        user.version = V17;
        user.name = "m/item/Armor";
        user.superName = "java/lang/Object";
        MethodNode use = new MethodNode(ACC_PUBLIC, "use", "(Ljava/lang/Object;)V", null, null);
        use.instructions.add(new org.objectweb.asm.tree.MethodInsnNode(INVOKESTATIC, "m/mixin/ArmorAccessor", "m$uuids", "()Ljava/util/EnumMap;", true));
        use.instructions.add(new org.objectweb.asm.tree.InsnNode(POP));
        use.instructions.add(new org.objectweb.asm.tree.VarInsnNode(ALOAD, 1));
        use.instructions.add(new org.objectweb.asm.tree.TypeInsnNode(CHECKCAST, "m/mixin/ArmorAccessor"));
        use.instructions.add(new org.objectweb.asm.tree.MethodInsnNode(INVOKEINTERFACE, "m/mixin/ArmorAccessor", "m$getMods", "()Lcom/google/common/collect/Multimap;", true));
        use.instructions.add(new org.objectweb.asm.tree.VarInsnNode(ASTORE, 2));
        use.instructions.add(new org.objectweb.asm.tree.VarInsnNode(ALOAD, 1));
        use.instructions.add(new org.objectweb.asm.tree.TypeInsnNode(CHECKCAST, "m/mixin/ArmorAccessor"));
        use.instructions.add(new org.objectweb.asm.tree.VarInsnNode(ALOAD, 2));
        use.instructions.add(new org.objectweb.asm.tree.MethodInsnNode(INVOKEINTERFACE, "m/mixin/ArmorAccessor", "m$setMods", "(Lcom/google/common/collect/Multimap;)V", true));
        use.instructions.add(new org.objectweb.asm.tree.InsnNode(RETURN));
        user.methods.add(use);

        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        Mixin1201.redirectStandIns(List.of(n, user), st);

        assertEquals(Set.of("m/mixin/ArmorAccessor"), st.droppedClasses);
        List<String> calls = new ArrayList<>();
        for (var in : use.instructions) {
            if (in instanceof org.objectweb.asm.tree.MethodInsnNode mi) calls.add(mi.owner + "." + mi.name + mi.desc);
            assertFalse(in instanceof org.objectweb.asm.tree.TypeInsnNode, "no cast to the accessor is left");
        }
        assertEquals(List.of("org/kylepitcock/legacyconnector/v1_20_1/migrate/Round12Compat.armorModifierUuids()Ljava/util/EnumMap;",
                "org/kylepitcock/legacyconnector/v1_20_1/migrate/Round6Compat.armorDefaultModifiers(Ljava/lang/Object;)Lcom/google/common/collect/Multimap;",
                "org/kylepitcock/legacyconnector/v1_20_1/migrate/Round6Compat.setArmorDefaultModifiers(Ljava/lang/Object;Lcom/google/common/collect/Multimap;)V"), calls);
    }

    private static AnnotationNode accessor(String field) {
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Accessor;");
        a.values = new ArrayList<>(List.of("value", field));
        return a;
    }
}
