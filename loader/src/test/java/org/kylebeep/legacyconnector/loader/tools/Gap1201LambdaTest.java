package org.kylebeep.legacyconnector.loader.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** A lambda for an interface whose method was reshaped links and fails on the first call: the survey lists it with the missing methods. */
class Gap1201LambdaTest {
    private static ClassNode type(String name, String above, String... methods) {
        ClassNode n = new ClassNode();
        n.name = name;
        n.superName = "java/lang/Object";
        n.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT;
        n.interfaces = above == null ? new ArrayList<>() : new ArrayList<>(List.of(above));
        for (String m : methods) n.methods.add(new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, m.substring(0, m.indexOf('(')), m.substring(m.indexOf('(')), null, null));
        return n;
    }

    private static InvokeDynamicInsnNode lambda(String type, String name, String desc) {
        Handle factory = new Handle(Opcodes.H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory", "()V", false);
        return new InvokeDynamicInsnNode(name, "()L" + type + ";", factory, Type.getMethodType(desc),
                new Handle(Opcodes.H_INVOKESTATIC, "dev/example/Mod", "draw", desc, false), Type.getMethodType(desc));
    }

    @Test
    void aLambdaOfAMethodTheInterfaceLostIsAGap() {
        ClassNode drawable = type("net/minecraft/Drawable", null, "render(Lnet/minecraft/Graphics;II)V");
        ClassNode below = type("net/minecraft/Gauge", drawable.name);
        var set = List.of(drawable, below);
        assertEquals("net/minecraft/Drawable.render(Lnet/minecraft/Pose;II)V<implemented by a lambda>",
                Gap1201.lambdaGap(lambda(drawable.name, "render", "(Lnet/minecraft/Pose;II)V"), set));
        assertNull(Gap1201.lambdaGap(lambda(drawable.name, "render", "(Lnet/minecraft/Graphics;II)V"), set));
        assertNull(Gap1201.lambdaGap(lambda(below.name, "render", "(Lnet/minecraft/Graphics;II)V"), set), "an inherited method is there");
        assertNull(Gap1201.lambdaGap(lambda("dev/absent/Library", "run", "()V"), set), "an unknown interface is reported as a missing class");
    }

    @Test
    void aLambdaOfALibrarysDataGenerationCallbackIsListedApart() {
        String mark = "<implemented by a lambda>";
        String library = "dev/library/Registrar$Bootstrap.run(Lnet/minecraft/data/worldgen/BootstrapContext;)V" + mark;
        String game = "net/minecraft/Drawable.render(Lnet/minecraft/data/PackOutput;)V" + mark;
        String runTime = "dev/library/Menu.open(Lnet/minecraft/world/entity/player/Player;)V" + mark;
        String call = "dev/library/Registrar$Bootstrap.run(Lnet/minecraft/data/worldgen/BootstrapContext;)V";
        assertEquals(List.of(library), Gap1201.generatorLambdas(new java.util.TreeSet<>(List.of(library, game, runTime, call)),
                java.util.Set.of("dev/library/Registrar$Bootstrap", "dev/library/Menu")));
    }
}
