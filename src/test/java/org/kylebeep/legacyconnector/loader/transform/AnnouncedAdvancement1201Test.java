package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_20_1.migrate.AdvancementCompat;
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
    private static final String HOLDER = "Lnet/minecraft/advancements/AdvancementHolder;", COMPONENT = "Lnet/minecraft/network/chat/Component;",
            OPERATION = "Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;", LINE = "Lnet/minecraft/network/chat/MutableComponent;";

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
    void aRedirectReachesTheCallTheGameMakes() throws Exception {
        MethodInsnNode call = theGamesCall("Lorg/spongepowered/asm/mixin/injection/Redirect;", "(" + HOLDER + ")" + COMPONENT);
        assertEquals("(L" + call.owner + ";" + call.desc.substring(1), wrapper.desc, "a redirect takes the object and the arguments of the call");
    }

    @Test
    void aWrappedOperationReachesIt() throws Exception {
        MethodInsnNode call = theGamesCall("Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;", "(" + HOLDER + OPERATION + ")" + COMPONENT);
        assertEquals("(L" + call.owner + ";" + call.desc.substring(1).replace(")", OPERATION + ")"), wrapper.desc);
    }

    @Test
    void aModifiedValueIsTheNameInTheLine() throws Exception {
        theGamesCall("Lcom/llamalad7/mixinextras/injector/ModifyExpressionValue;", "(" + COMPONENT + ")" + COMPONENT);
        assertEquals("(" + LINE + ")" + LINE, wrapper.desc);
    }

    @Test
    void theNameIsTakenFromTheLineAndPutBack() {
        Component player = Component.literal("Steve"), name = Component.literal("Stone Age"), other = Component.literal("Click");
        var line = Component.translatable("chat.type.advancement.task", player, name);
        assertSame(name, AdvancementCompat.announcedName(line));
        assertSame(line, AdvancementCompat.renamed(name, line));
        assertEquals(Component.translatable("chat.type.advancement.task", player, other), AdvancementCompat.renamed(other, line));
        assertSame(name, AdvancementCompat.nameIn(args -> line, null, null).call((Object) null));
        var foreign = Component.literal("made by another mod");
        assertSame(foreign, AdvancementCompat.announcedName(foreign));
        assertSame(foreign, AdvancementCompat.renamed(foreign, foreign));
    }

    private MethodNode wrapper;

    /** Sends a hook of the kind through the rows; the wrapper it became, and the one call of the game's class that hook names. */
    private MethodInsnNode theGamesCall(String kind, String handler) throws Exception {
        ClassNode mixin = new ClassNode();
        mixin.version = Opcodes.V17;
        mixin.access = Opcodes.ACC_PUBLIC;
        mixin.name = "m/TitleMixin";
        mixin.superName = "java/lang/Object";
        mixin.invisibleAnnotations = new ArrayList<>(List.of(annotation("Lorg/spongepowered/asm/mixin/Mixin;", "value",
                new ArrayList<Object>(List.of(Type.getObjectType("net/minecraft/server/PlayerAdvancements"))))));
        MethodNode hook = new MethodNode(Opcodes.ACC_PRIVATE, "title", handler, null, null);
        hook.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        hook.instructions.add(new InsnNode(Opcodes.ARETURN));
        hook.maxStack = 1;
        hook.maxLocals = 3;
        AnnotationNode at = annotation("Lorg/spongepowered/asm/mixin/injection/At;", "value", "INVOKE", "target", HOLDER + "getChatComponent()" + COMPONENT);
        hook.visibleAnnotations = new ArrayList<>(List.of(annotation(kind, "method",
                new ArrayList<Object>(List.of("award(" + HOLDER + "Ljava/lang/String;)Z")), "at", kind.endsWith("/Redirect;") ? at : new ArrayList<Object>(List.of(at)))));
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
                    if (!a.desc.equals(kind)) continue;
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
        // every helper the wrapper calls exists as it calls it
        for (var insn : moved.instructions) {
            if (!(insn instanceof MethodInsnNode c) || c.getOpcode() != Opcodes.INVOKESTATIC || !c.owner.startsWith("org/kylebeep/")) continue;
            assertTrue(java.util.Arrays.stream(Class.forName(c.owner.replace('/', '.'), false, getClass().getClassLoader()).getMethods())
                    .anyMatch(h -> h.getName().equals(c.name) && Type.getMethodDescriptor(h).equals(c.desc)), c.owner + "." + c.name + c.desc);
        }
        wrapper = moved;
        return call;
    }
}
