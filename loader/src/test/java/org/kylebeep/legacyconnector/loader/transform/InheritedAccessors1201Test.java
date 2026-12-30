package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Accessors of members that moved into a super class of their target ({@link InheritedAccessors1201}). */
class InheritedAccessors1201Test implements Opcodes {
    private static final String CLIENT = "net/minecraft/client/multiplayer/ClientPacketListener";
    private static final String CLIENT_COMMON = "net/minecraft/client/multiplayer/ClientCommonPacketListenerImpl";
    private static final String SERVER = "net/minecraft/server/network/ServerGamePacketListenerImpl";
    private static final String SERVER_COMMON = "net/minecraft/server/network/ServerCommonPacketListenerImpl";
    private static final String GAME = "Lnet/minecraft/client/Minecraft;";

    @Test
    void anAccessorGoesToTheClassThatDeclaresTheFieldAndTheInterfaceStillHasIt() {
        ClassNode n = mixin("m/mixin/ClientAccessor", true, CLIENT);
        n.methods.add(gen("getMinecraft", "()" + GAME, "Accessor", null));
        n.methods.add(gen("getLevel", "()Lnet/minecraft/client/multiplayer/ClientLevel;", "Accessor", null));
        Mixin1201.Stats st = new Mixin1201.Stats();
        assertEquals(1, InheritedAccessors1201.apply(n, List.of(CLIENT), new Mc1201Hierarchy(), st));
        assertEquals(List.of("getLevel"), names(n), "the listener's own field stays");
        ClassNode up = st.addedNodes.get(0);
        assertEquals(List.of("getMinecraft"), names(up));
        assertEquals(List.of(CLIENT_COMMON), Mixin1201.targetsOf(up));
        assertEquals(List.of(up.name), n.interfaces, "a call through the mod's interface finds the method above it");
        assertTrue((up.access & ACC_INTERFACE) != 0);
        String config = Mixin1201.config("{\"package\":\"m.mixin\",\"mixins\":[\"ClientAccessor\"]}", st.droppedClasses, st.addedClasses, null);
        assertTrue(config.contains("\"ClientAccessor\",\"ClientAccessor" + InheritedAccessors1201.SUFFIX + "1\""), config);
    }

    @Test
    void theWholeTranslationDoesIt() {
        ClassNode n = mixin("m/mixin/ServerAccessor", true, SERVER);
        n.methods.add(gen("getServer", "()Lnet/minecraft/server/MinecraftServer;", "Accessor", "server"));
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.load(), st);
        assertEquals(List.of(), st.dropped);
        assertEquals(List.of(SERVER_COMMON), Mixin1201.targetsOf(st.addedNodes.get(0)));
        assertEquals(List.of(), names(n));
    }

    @Test
    void aSetterOfAFinalFieldMayWriteItAndAnInvokerMovesToo() {
        ClassNode n = mixin("m/mixin/ServerAccessor", true, SERVER);
        n.methods.add(gen("setServer", "(Lnet/minecraft/server/MinecraftServer;)V", "Accessor", null));
        n.methods.add(gen("callIsSingleplayerOwner", "()Z", "Invoker", null));
        Mixin1201.Stats st = new Mixin1201.Stats();
        assertEquals(2, InheritedAccessors1201.apply(n, List.of(SERVER), new Mc1201Hierarchy(), st));
        assertEquals(1, st.addedNodes.size(), "one added mixin per declaring class");
        MethodNode setter = st.addedNodes.get(0).methods.get(0);
        assertTrue(setter.visibleAnnotations.stream().anyMatch(a -> a.desc.endsWith("/Mutable;")));
    }

    @Test
    void aMixinClassCallsItOnTheClassThatHasIt() {
        ClassNode n = mixin("m/mixin/ClientMixin", false, CLIENT);
        n.methods.add(gen("getMinecraft", "()" + GAME, "Accessor", null));
        MethodNode use = new MethodNode(ACC_PRIVATE, "use", "()V", null, null);
        MethodInsnNode call = new MethodInsnNode(INVOKEVIRTUAL, n.name, "getMinecraft", "()" + GAME, false);
        use.instructions.add(new VarInsnNode(ALOAD, 0));
        use.instructions.add(call);
        use.instructions.add(new InsnNode(POP));
        use.instructions.add(new InsnNode(RETURN));
        n.methods.add(use);
        Mixin1201.Stats st = new Mixin1201.Stats();
        assertEquals(1, InheritedAccessors1201.apply(n, List.of(CLIENT), new Mc1201Hierarchy(), st));
        assertEquals(CLIENT_COMMON, call.owner);
        assertEquals(List.of(), n.interfaces);
        assertEquals(0, st.addedNodes.get(0).access & ACC_INTERFACE);
    }

    @Test
    void anAccessorOfAnUnknownOrOwnMemberStays() {
        ClassNode n = mixin("m/mixin/ClientAccessor", true, CLIENT);
        n.methods.add(gen("getNothing", "()" + GAME, "Accessor", null));
        n.methods.add(gen("getLevel", "()Lnet/minecraft/client/multiplayer/ClientLevel;", "Accessor", null));
        Mixin1201.Stats st = new Mixin1201.Stats();
        assertEquals(0, InheritedAccessors1201.apply(n, List.of(CLIENT), new Mc1201Hierarchy(), st));
        assertEquals(2, n.methods.size());
        assertTrue(st.addedNodes.isEmpty());
    }

    private static List<String> names(ClassNode n) {
        return n.methods.stream().map(m -> m.name).toList();
    }

    private static MethodNode gen(String name, String desc, String kind, String value) {
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, name, desc, null, null);
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/" + kind + ";");
        if (value != null) a.values = new ArrayList<>(List.of("value", value));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        return m;
    }

    private static ClassNode mixin(String name, boolean isInterface, String target) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_ABSTRACT | (isInterface ? ACC_INTERFACE : ACC_SUPER);
        n.name = name;
        n.superName = "java/lang/Object";
        n.interfaces = new ArrayList<>();
        AnnotationNode a = new AnnotationNode(Mixin1201.MIXIN);
        a.values = new ArrayList<>(List.of("value", new ArrayList<>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        return n;
    }
}
