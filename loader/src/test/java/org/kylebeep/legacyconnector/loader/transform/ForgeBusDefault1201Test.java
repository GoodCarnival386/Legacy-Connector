package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/** A class subscribed to the FORGE bus by its annotation whose object the mod also registers on the mod bus keeps its instance handlers (#742). */
class ForgeBusDefault1201Test {
    private static final String SUBSCRIBE = "Lnet/neoforged/bus/api/SubscribeEvent;";

    private static MethodNode handler(ClassNode owner, String name, int access, String event) {
        MethodNode m = new MethodNode(access, name, "(L" + event + ";)V", null, null);
        m.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode(SUBSCRIBE)));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        owner.methods.add(m);
        return m;
    }

    @Test
    void onlyStaticHandlersOfModBusEventsAreInert() {
        ClassNode events = new ClassNode();
        events.name = "mod/RegistryEvents";
        events.superName = "java/lang/Object";
        AnnotationNode sub = new AnnotationNode("Lnet/neoforged/fml/common/EventBusSubscriber;");
        sub.values = new ArrayList<>(List.of("modid", "mod", "bus", new String[] {"Lnet/neoforged/fml/common/EventBusSubscriber$Bus;", "FORGE"}));
        events.visibleAnnotations = new ArrayList<>(List.of(sub));
        // the mod's own event class stands in for RegisterEvent: what counts is the mod bus interface
        ClassNode register = new ClassNode();
        register.name = "mod/ModBusEvent";
        register.superName = "java/lang/Object";
        register.interfaces = new ArrayList<>(List.of("net/neoforged/fml/event/IModBusEvent"));
        ClassNode game = new ClassNode();
        game.name = "mod/GameEvent";
        game.superName = "java/lang/Object";
        MethodNode blocks = handler(events, "registerBlocks", Opcodes.ACC_PUBLIC, register.name);
        MethodNode overlays = handler(events, "registerOverlays", Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, register.name);
        MethodNode commands = handler(events, "registerCommands", Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, game.name);
        Mc1201Hierarchy hierarchy = new Mc1201Hierarchy().add(events).add(register).add(game);
        assertEquals(1, ForgeBusDefault1201.apply(events, hierarchy, ShimIndex.empty(), java.util.Set.of()));
        assertEquals(1, blocks.visibleAnnotations.size(), "the object the mod registers itself keeps its handler");
        assertTrue(overlays.visibleAnnotations.isEmpty(), "the annotation's own subscription never had this event");
        assertEquals(1, commands.visibleAnnotations.size());
    }

    /** Forge 25 posted the colours on the main bus (its ForgeHooksClient), Forge 28 on the mods' own. */
    @Test
    void theColoursOfA1132ModStay() {
        String colours = "net/neoforged/neoforge/client/event/RegisterColorHandlersEvent$Item";
        for (boolean old : new boolean[] {true, false}) {
            ClassNode events = new ClassNode();
            events.name = "mod/Colours";
            events.superName = "java/lang/Object";
            events.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lnet/neoforged/fml/common/EventBusSubscriber;")));
            ClassNode event = new ClassNode();
            event.name = colours;
            event.superName = "java/lang/Object";
            event.interfaces = new ArrayList<>(List.of("net/neoforged/fml/event/IModBusEvent"));
            MethodNode items = handler(events, "onItemColors", Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, colours);
            int inert = ForgeBusDefault1201.apply(events, new Mc1201Hierarchy().add(events).add(event), ShimIndex.empty(),
                    old ? ForgeBusDefault1201.MAIN_BUS_1132 : java.util.Set.of());
            assertEquals(old ? 0 : 1, inert);
            assertEquals(old ? 1 : 0, items.visibleAnnotations.size());
        }
    }
}
