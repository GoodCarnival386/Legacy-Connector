package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A 1.18.2 region mod's mixin of {@code BiomeSource} (the shape of the original TerraBlender's): it keeps the biomes the source was built with, and later puts a set
 * with its regions' biomes in their place and has the feature lists built again. Without all of it the regions' biomes are placed, but neither found nor grown on.
 */
class RegionBiomeSource1182Test implements Opcodes {
    private static final String SOURCE = "net/minecraft/world/level/biome/BiomeSource", MIXIN = "mod/BiomeSourceMixin";
    private static final String SET = "Ljava/util/Set;", SUPPLIER = "Ljava/util/function/Supplier;", LIST = "Ljava/util/List;";
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";

    private static AnnotationNode shadow() {
        return new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;");
    }

    private static MethodNode method(ClassNode n, int access, String name, String desc) {
        MethodNode m = new MethodNode(access, name, desc, null, null);
        m.maxLocals = 3;
        m.maxStack = 3;
        n.methods.add(m);
        return m;
    }

    private static ClassNode regionMixin() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_ABSTRACT;
        n.name = MIXIN;
        n.superName = "java/lang/Object";
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(SOURCE)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        for (String[] f : new String[][] {{"possibleBiomes", SET}, {"featuresPerStep", SUPPLIER}}) {
            FieldNode s = new FieldNode(ACC_PUBLIC, f[0], f[1], null, null);
            s.visibleAnnotations = new ArrayList<>(List.of(shadow()));
            n.fields.add(s);
        }
        n.fields.add(new FieldNode(ACC_PRIVATE, "first", LIST, null, null));
        MethodNode build = new MethodNode(ACC_ABSTRACT, "buildFeaturesPerStep", "(" + LIST + "Z)" + LIST, null, null);
        build.visibleAnnotations = new ArrayList<>(List.of(shadow()));
        n.methods.add(build);

        MethodNode init = method(n, ACC_PROTECTED, "onInit", "(" + LIST + CI + ")V");
        init.instructions.add(new VarInsnNode(ALOAD, 0));
        init.instructions.add(new VarInsnNode(ALOAD, 1));
        init.instructions.add(new FieldInsnNode(PUTFIELD, MIXIN, "first", LIST));
        init.instructions.add(new InsnNode(RETURN));
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "RETURN"));
        AnnotationNode inject = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        inject.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of("<init>(" + LIST + ")V")), "at", new ArrayList<Object>(List.of(at))));
        init.visibleAnnotations = new ArrayList<>(List.of(inject));

        MethodNode append = method(n, ACC_PUBLIC, "append", "(" + SET + ")V");
        append.instructions.add(new VarInsnNode(ALOAD, 0));
        append.instructions.add(new VarInsnNode(ALOAD, 1));
        append.instructions.add(new FieldInsnNode(PUTFIELD, MIXIN, "possibleBiomes", SET));
        append.instructions.add(new InsnNode(RETURN));

        MethodNode lists = method(n, ACC_PRIVATE | ACC_SYNTHETIC, "lambda$update$0", "()" + LIST);
        lists.instructions.add(new VarInsnNode(ALOAD, 0));
        lists.instructions.add(new VarInsnNode(ALOAD, 0));
        lists.instructions.add(new FieldInsnNode(GETFIELD, MIXIN, "possibleBiomes", SET));
        lists.instructions.add(new MethodInsnNode(INVOKESTATIC, "java/util/List", "copyOf", "(Ljava/util/Collection;)" + LIST, true));
        lists.instructions.add(new InsnNode(ICONST_1));
        lists.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, MIXIN, "buildFeaturesPerStep", "(" + LIST + "Z)" + LIST, false));
        lists.instructions.add(new InsnNode(ARETURN));
        MethodNode update = method(n, ACC_PUBLIC, "update", "()V");
        update.instructions.add(new VarInsnNode(ALOAD, 0));
        update.instructions.add(new VarInsnNode(ALOAD, 0));
        update.instructions.add(new InvokeDynamicInsnNode("get", "(L" + MIXIN + ";)" + SUPPLIER, new Handle(H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory",
                "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;",
                false), Type.getMethodType("()Ljava/lang/Object;"), new Handle(H_INVOKEVIRTUAL, MIXIN, "lambda$update$0", "()" + LIST, false), Type.getMethodType("()" + LIST)));
        update.instructions.add(new FieldInsnNode(PUTFIELD, MIXIN, "featuresPerStep", SUPPLIER));
        update.instructions.add(new InsnNode(RETURN));
        return n;
    }

    private static Mixin1201.Stats translate(ClassNode n, String source) {
        Mixin1201.Stats st = new Mixin1201.Stats();
        st.repair.source = source;
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource(source), st);
        return st;
    }

    private static List<String> helpers(ClassNode n, String method) {
        List<String> out = new ArrayList<>();
        for (MethodNode m : n.methods) if (m.name.equals(method)) for (var in : m.instructions) {
            if (in instanceof MethodInsnNode c && c.owner.endsWith("1182")) out.add(c.name + c.desc);
        }
        return out;
    }

    @Test
    void theRegionsBiomesReachTheSource() {
        ClassNode n = regionMixin();
        Mixin1201.Stats st = translate(n, "1.18.2");
        String notes = String.valueOf(st.repair.notes);
        assertEquals(0, st.repair.dropped + st.repair.atDropped, notes);
        assertTrue(st.repair.notes.stream().noneMatch(s -> s.contains("answers a default")), notes);
        assertEquals(List.of("setPossibleBiomes(L" + SOURCE + ";" + SET + ")V"), helpers(n, "append"));
        assertEquals(List.of("setFeaturesPerStep(L" + SOURCE + ";" + SUPPLIER + ")V"), helpers(n, "update"));
        assertEquals(List.of("possibleBiomes(L" + SOURCE + ";)" + SET, "buildFeaturesPerStep(L" + SOURCE + ";" + LIST + "Z)" + LIST), helpers(n, "lambda$update$0"));
    }

    @Test
    void theHookOfTheConstructorGetsTheSourcesOwnBiomes() {
        ClassNode n = regionMixin();
        translate(n, "1.18.2");
        assertTrue(n.methods.stream().anyMatch(m -> helpers(n, m.name).equals(List.of("firstBiomes(Ljava/lang/Object;)" + LIST))
                && m.desc.equals("(" + CI + ")V")), () -> n.methods.stream().map(m -> m.name + m.desc).toList().toString());
    }

    /** Until 1.18.1 the list held the biomes, not their holders: that hook does not get a list of the wrong things. */
    @Test
    void anOlderVersionsHookDoesNotGetHolders() {
        ClassNode n = regionMixin();
        translate(n, "1.18.1");
        for (MethodNode m : n.methods) assertTrue(helpers(n, m.name).stream().noneMatch(c -> c.startsWith("firstBiomes")), m.name);
    }
}
