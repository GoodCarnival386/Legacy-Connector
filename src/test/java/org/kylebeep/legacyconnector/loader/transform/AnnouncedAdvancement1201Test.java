package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.injection.selectors.ElementNode;
import org.spongepowered.asm.mixin.injection.selectors.MemberMatcher;

/**
 * A mod's hook on the advancement's name in the chat line ({@code PlayerAdvancements.award}, the call of {@code getChatComponent}). 1.21.1 makes the line in
 * a lambda through {@code AdvancementType.createAnnouncement}: an S row leads the hook into the lambda and a W row to that call. What comes out has to fit
 * the game's own class: the method it names, the call in it and what the call hands over.
 */
class AnnouncedAdvancement1201Test {
    private static final String HOLDER = "Lnet/minecraft/advancements/AdvancementHolder;", COMPONENT = "Lnet/minecraft/network/chat/Component;";

    private static AnnotationNode annotation(String type, Object... values) {
        AnnotationNode a = new AnnotationNode(type);
        a.values = new ArrayList<>(List.of(values));
        return a;
    }

    private static Object value(AnnotationNode a, String key) {
        int i = a.values.indexOf(key);
        Object v = a.values.get(i + 1);
        return v instanceof List<?> l ? l.get(0) : v;
    }

    @Test
    void theHookReachesTheCallTheGameMakes() throws Exception {
        ClassNode mixin = new ClassNode();
        mixin.version = Opcodes.V17;
        mixin.access = Opcodes.ACC_PUBLIC;
        mixin.name = "m/TitleMixin";
        mixin.superName = "java/lang/Object";
        mixin.invisibleAnnotations = new ArrayList<>(List.of(annotation("Lorg/spongepowered/asm/mixin/Mixin;", "value",
                new ArrayList<Object>(List.of(Type.getObjectType("net/minecraft/server/PlayerAdvancements"))))));
        MethodNode hook = new MethodNode(Opcodes.ACC_PRIVATE, "title", "(" + HOLDER + ")" + COMPONENT, null, null);
        hook.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        hook.instructions.add(new InsnNode(Opcodes.ARETURN));
        hook.maxStack = 1;
        hook.maxLocals = 2;
        hook.visibleAnnotations = new ArrayList<>(List.of(annotation("Lorg/spongepowered/asm/mixin/injection/Redirect;", "method",
                new ArrayList<Object>(List.of("award(" + HOLDER + "Ljava/lang/String;)Z")), "at",
                annotation("Lorg/spongepowered/asm/mixin/injection/At;", "value", "INVOKE", "target", HOLDER + "getChatComponent()" + COMPONENT))));
        mixin.methods.add(hook);
        Mixin1201.Stats stats = new Mixin1201.Stats();
        Mixin1201.apply(mixin, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), stats);
        assertEquals(0, stats.repair.dropped, String.valueOf(stats.repair.notes));

        MethodNode moved = null;
        AnnotationNode redirect = null;
        for (MethodNode m : mixin.methods) {
            for (var list : new ArrayList<>(java.util.Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations))) {
                if (list == null) continue;
                for (AnnotationNode a : list) {
                    if (!a.desc.endsWith("/Redirect;")) continue;
                    assertEquals(null, moved, "one hook");
                    moved = m;
                    redirect = a;
                }
            }
        }
        assertNotNull(moved);
        String target = (String) value((AnnotationNode) value(redirect, "at"), "target");

        ClassNode game = new ClassNode();
        try (InputStream in = AnnouncedAdvancement1201Test.class.getClassLoader().getResourceAsStream("net/minecraft/server/PlayerAdvancements.class")) {
            new ClassReader(in).accept(game, 0);
        }
        MemberMatcher selector = MemberMatcher.parse((String) value(redirect, "method"), null);
        List<MethodInsnNode> found = new ArrayList<>();
        for (MethodNode m : game.methods) {
            if (!selector.match(ElementNode.of(game, m)).isExactMatch()) continue;
            for (var insn : m.instructions) if (insn instanceof MethodInsnNode c && ("L" + c.owner + ";" + c.name + c.desc).equals(target)) found.add(c);
        }
        assertEquals(1, found.size(), target);
        MethodInsnNode call = found.get(0);
        assertEquals(Opcodes.INVOKEVIRTUAL, call.getOpcode());
        assertEquals("(L" + call.owner + ";" + call.desc.substring(1), moved.desc, "a redirect takes the object and the arguments of the call");
    }
}
