package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Injectors of methods 1.21.1 moved to another class, in a mixin whose other injectors stay: the moving ones are split into a copy that moves on its own
 * ({@code Mixin1201.splitMoved}); shadows the copy uses become plain references ({@code ShadowsToSuper}); a body that moved unchanged moves the @At owners.
 */
class MovedInjectorSplitTest implements Opcodes {
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";
    private static final String PLAYER = "net/minecraft/world/entity/player/Player";
    private static final String SERVER_PLAYER = "net/minecraft/server/level/ServerPlayer";
    private static final String UPDATE_OLD = "(Lcom/mojang/datafixers/DataFixer;Lnet/minecraft/util/datafix/DataFixTypes;Lnet/minecraft/nbt/CompoundTag;II)Lnet/minecraft/nbt/CompoundTag;";

    private static ClassNode mixin(String name, String target, String superName) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_ABSTRACT;
        n.name = name;
        n.superName = superName;
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        return n;
    }

    private static MethodNode method(ClassNode n, int access, String name, String desc) {
        MethodNode m = new MethodNode(access, name, desc, null, null);
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = 20;
        m.maxStack = 6;
        n.methods.add(m);
        return m;
    }

    private static AnnotationNode inject(MethodNode m, String selector, String at, String target) {
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        AnnotationNode point = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        point.values = new ArrayList<>(target == null ? List.of("value", at) : List.of("value", at, "target", target));
        a.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(selector)), "at", new ArrayList<Object>(List.of(point))));
        if (m.invisibleAnnotations == null) m.invisibleAnnotations = new ArrayList<>();
        m.invisibleAnnotations.add(a);
        return a;
    }

    private static Mixin1201.Stats run(ClassNode n) {
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        return st;
    }

    private static List<String> targets(ClassNode n) {
        return Mixin1201.targetsOf(n);
    }

    private static List<AnnotationNode> injectors(ClassNode n) {
        List<AnnotationNode> out = new ArrayList<>();
        for (MethodNode m : n.methods) if (m.invisibleAnnotations != null) for (AnnotationNode a : m.invisibleAnnotations) if (a.desc.endsWith("/Inject;")) out.add(a);
        return out;
    }

    private static Object value(AnnotationNode a, String key) {
        for (int i = 0; a.values != null && i + 1 < a.values.size(); i += 2) if (key.equals(a.values.get(i))) return a.values.get(i + 1);
        return null;
    }

    @Test
    void injectorOfAMethodThatMovedToASubclassIsSplitOffWithItsShadow() {
        // Botania's PlayerMixin: the riding statistics injector (it calls the shadow awardStat) moves to ServerPlayer, the attack injector stays on Player
        ClassNode n = mixin("m/PlayerMixin", PLAYER, "net/minecraft/world/entity/LivingEntity");
        MethodNode shadow = new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, "awardStat", "(Lnet/minecraft/resources/ResourceLocation;I)V", null, null);
        shadow.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        n.methods.add(shadow);
        MethodNode ride = method(n, ACC_PRIVATE, "onRide", "(DDD" + CI + ")V");
        ride.instructions.insert(new MethodInsnNode(INVOKEVIRTUAL, "m/PlayerMixin", "awardStat", "(Lnet/minecraft/resources/ResourceLocation;I)V", false));
        ride.instructions.insert(new InsnNode(ICONST_1));
        ride.instructions.insert(new InsnNode(ACONST_NULL));
        ride.instructions.insert(new VarInsnNode(ALOAD, 0));
        inject(ride, "checkRidingStatistics", "INVOKE_ASSIGN", "Lnet/minecraft/world/entity/player/Player;getVehicle()Lnet/minecraft/world/entity/Entity;");
        inject(method(n, ACC_PRIVATE, "onAttack", "(Lnet/minecraft/world/entity/Entity;" + CI + ")V"), "attack", "HEAD", null);
        Mixin1201.Stats st = run(n);
        assertEquals(List.of(PLAYER), targets(n), "the original stays on Player");
        assertEquals(List.of(List.of("attack")), injectors(n).stream().map(a -> value(a, "method")).toList());
        assertEquals(1, st.addedNodes.size());
        ClassNode copy = st.addedNodes.get(0);
        assertEquals("m/PlayerMixin$Moved", copy.name);
        assertEquals(List.of("m/PlayerMixin$Moved"), st.addedClasses.get("m/PlayerMixin"));
        assertEquals(List.of(SERVER_PLAYER), targets(copy));
        AnnotationNode moved = injectors(copy).get(0);
        assertEquals(List.of("checkRidingStatistics"), value(moved, "method"));
        // the body moved unchanged: its call of getVehicle on this names ServerPlayer now
        AnnotationNode at = (AnnotationNode) ((List<?>) value(moved, "at")).get(0);
        assertEquals("Lnet/minecraft/server/level/ServerPlayer;getVehicle()Lnet/minecraft/world/entity/Entity;", value(at, "target"));
        // the shadow is gone; the handler calls Player.awardStat, which ServerPlayer inherits
        assertFalse(copy.methods.stream().anyMatch(m -> m.name.equals("awardStat")));
        MethodNode handler = copy.methods.stream().filter(m -> m.name.equals("onRide")).findFirst().orElseThrow();
        MethodInsnNode call = null;
        for (AbstractInsnNode in : handler.instructions) if (in instanceof MethodInsnNode c && c.name.equals("awardStat")) call = c;
        assertNotNull(call);
        assertEquals(PLAYER, call.owner);
        assertFalse(copy.methods.stream().anyMatch(m -> m.name.equals("onAttack")), "the staying injector is not copied");
    }

    @Test
    void staticMethodThatBecameAnInstanceMethodOfItsArgumentTakesTheInstance() {
        // Railways' NbtUtilsMixin: update(fixer, type, tag, v, nv) moved onto the type (DataFixTypes.update); readBlockState stays on NbtUtils
        ClassNode n = mixin("m/NbtUtilsMixin", "net/minecraft/nbt/NbtUtils", "java/lang/Object");
        inject(method(n, ACC_PRIVATE | ACC_STATIC, "onUpdate", UPDATE_OLD.substring(0, UPDATE_OLD.indexOf(')')) + CIR + ")V"), "update" + UPDATE_OLD, "RETURN", null);
        inject(method(n, ACC_PRIVATE | ACC_STATIC, "onRead", "(Lnet/minecraft/core/HolderGetter;Lnet/minecraft/nbt/CompoundTag;" + CIR + ")V"), "readBlockState", "HEAD", null);
        Mixin1201.Stats st = run(n);
        assertEquals(List.of("net/minecraft/nbt/NbtUtils"), targets(n));
        assertEquals(1, st.addedNodes.size(), String.valueOf(st.dropped));
        ClassNode copy = st.addedNodes.get(0);
        assertEquals(List.of("net/minecraft/util/datafix/DataFixTypes"), targets(copy));
        // an instance wrapper on the 1.21.1 shape hands the instance to the static handler as its old DataFixTypes parameter
        MethodNode wrapper = copy.methods.stream().filter(m -> (m.access & ACC_STATIC) == 0
                && m.desc.equals("(Lcom/mojang/datafixers/DataFixer;Lnet/minecraft/nbt/CompoundTag;II" + CIR + ")V")).findFirst().orElse(null);
        assertNotNull(wrapper, copy.methods.stream().map(m -> m.name + m.desc).toList().toString());
        boolean castThis = false;
        for (AbstractInsnNode in : wrapper.instructions) {
            if (in instanceof TypeInsnNode t && t.getOpcode() == CHECKCAST && t.desc.equals("net/minecraft/util/datafix/DataFixTypes")
                    && t.getPrevious() instanceof VarInsnNode v && v.var == 0) castThis = true;
        }
        assertTrue(castThis, "old parameter 1 is the instance");
        AnnotationNode moved = injectors(copy).stream().filter(a -> ((List<?>) value(a, "method")).get(0).toString().startsWith("update")).findFirst().orElseThrow();
        assertEquals(List.of("update(Lcom/mojang/datafixers/DataFixer;Lnet/minecraft/nbt/CompoundTag;II)Lnet/minecraft/nbt/CompoundTag;"), value(moved, "method"));
    }

    @Test
    void mixinWhoseInjectorsAllStayIsNotSplit() {
        ClassNode n = mixin("m/OnlyAttackMixin", PLAYER, "java/lang/Object");
        inject(method(n, ACC_PRIVATE, "onAttack", "(Lnet/minecraft/world/entity/Entity;" + CI + ")V"), "attack", "HEAD", null);
        Mixin1201.Stats st = run(n);
        assertTrue(st.addedNodes.isEmpty());
        assertEquals(List.of(PLAYER), targets(n));
    }

    @Test
    void copyNeedingAPrivateShadowIsLeftOutAndNamed() {
        // a shadow of something 1.21.1 does not declare on Player or above cannot become a plain call: the moved injector is left out, the rest applies
        ClassNode n = mixin("m/RideMixin", PLAYER, "java/lang/Object");
        MethodNode shadow = new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, "noSuchMethod", "()V", null, null);
        shadow.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        n.methods.add(shadow);
        MethodNode ride = method(n, ACC_PRIVATE, "onRide", "(DDD" + CI + ")V");
        ride.instructions.insert(new MethodInsnNode(INVOKEVIRTUAL, "m/RideMixin", "noSuchMethod", "()V", false));
        ride.instructions.insert(new VarInsnNode(ALOAD, 0));
        inject(ride, "checkRidingStatistics", "HEAD", null);
        inject(method(n, ACC_PRIVATE, "onAttack", "(Lnet/minecraft/world/entity/Entity;" + CI + ")V"), "attack", "HEAD", null);
        Mixin1201.Stats st = run(n);
        assertTrue(st.addedNodes.isEmpty());
        assertTrue(st.dropped.stream().anyMatch(d -> d.startsWith("m/RideMixin") && d.contains("checkRidingStatistics")), String.valueOf(st.dropped));
        assertEquals(List.of(List.of("attack")), injectors(n).stream().map(a -> value(a, "method")).toList());
    }
}
