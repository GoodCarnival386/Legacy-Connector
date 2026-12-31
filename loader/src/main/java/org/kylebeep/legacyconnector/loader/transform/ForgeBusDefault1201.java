package org.kylebeep.legacyconnector.loader.transform;

import java.util.Set;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * {@code @Mod.EventBusSubscriber} without {@code bus = MOD} subscribes to the FORGE bus in Forge 1.20.1, where mod bus events (registration events, setup
 * events, {@code RegisterGuiOverlaysEvent}...) are never posted: such a handler never ran. NeoForge's automatic subscriber puts a handler of a mod bus event
 * on the mod bus whatever the annotation says, so the handler would run (Iron's Spells registered its overlays twice: once from its own
 * {@code addListener}, once from the stray annotation). The {@code @SubscribeEvent} of those handlers is removed.
 *
 * <p>Static handlers only: the annotation on the class never subscribed an instance method, in Forge nor here ({@link Subscribers1201} takes such a class
 * away from NeoForge's scan). Its instance handlers run when the mod registers an object of the class itself, on the mod bus as well
 * ({@code modBus.register(RegistryEvents.getInstance())}): without their annotation the mod's blocks and creatures were never registered (#742).
 *
 * <p>Forge 25 (1.13.2) posted a few of today's mod bus events on its main bus, the one such an annotation means ({@code ForgeHooksClient.onItemColorsInit}):
 * a 1.13.2 mod's handlers of those stay ({@link #MAIN_BUS_1132}), or its blocks and items are drawn without their colours.
 */
final class ForgeBusDefault1201 {
    private ForgeBusDefault1201() {}

    private static final String SUBSCRIBER = "Lnet/neoforged/fml/common/EventBusSubscriber;";
    private static final String SUBSCRIBE = "Lnet/neoforged/bus/api/SubscribeEvent;";
    private static final String MOD_BUS_EVENT = "net/neoforged/fml/event/IModBusEvent";

    /** The events that moved to the mods' own buses after 1.13.2, by their names after translation; the runtime's {@code MainBus1132} has the same for listeners. */
    static final Set<String> MAIN_BUS_1132 = Set.of(
            "org/kylebeep/legacyconnector/v1_18_2/client/ModelRegistry1182",
            "org/kylebeep/legacyconnector/v1_18_2/client/TextureStitchPre1182",
            "net/neoforged/neoforge/client/event/TextureAtlasStitchedEvent",
            "net/neoforged/neoforge/client/event/RegisterColorHandlersEvent",
            "net/neoforged/neoforge/client/event/RegisterColorHandlersEvent$Block",
            "net/neoforged/neoforge/client/event/RegisterColorHandlersEvent$Item",
            "net/neoforged/neoforge/client/event/ModelEvent$BakingCompleted",
            "net/neoforged/neoforge/client/event/ModelEvent$ModifyBakingResult");

    /**
     * @param onMainBus mod bus events that were posted on the main bus in the mod's own version
     * @return the number of handlers made inert
     */
    static int apply(ClassNode node, Mc1201Hierarchy hierarchy, ShimIndex shim, Set<String> onMainBus) {
        if (node.visibleAnnotations == null) return 0;
        AnnotationNode sub = null;
        for (AnnotationNode a : node.visibleAnnotations) if (SUBSCRIBER.equals(a.desc)) sub = a;
        if (sub == null || isModBus(sub)) return 0;
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.visibleAnnotations == null || (m.access & org.objectweb.asm.Opcodes.ACC_STATIC) == 0) continue;
            Type[] params = Type.getArgumentTypes(m.desc);
            if (params.length != 1 || params[0].getSort() != Type.OBJECT) continue;
            if (onMainBus.contains(params[0].getInternalName()) || !modBusEvent(params[0].getInternalName(), hierarchy, shim)) continue;
            if (m.visibleAnnotations.removeIf(a -> SUBSCRIBE.equals(a.desc))) n++;
        }
        return n;
    }

    private static boolean isModBus(AnnotationNode sub) {
        if (sub.values == null) return false;
        for (int i = 0; i + 1 < sub.values.size(); i += 2) {
            if ("bus".equals(sub.values.get(i)) && sub.values.get(i + 1) instanceof String[] e && e.length == 2 && "MOD".equals(e[1])) return true;
        }
        return false;
    }

    static boolean modBusEvent(String type, Mc1201Hierarchy hierarchy, ShimIndex shim) {
        for (int depth = 0; type != null && depth < 24; depth++) {
            ClassInfo info = shim.get(type);
            if (info == null) return hierarchy.isSubclassOf(type, MOD_BUS_EVENT);
            if (info.interfaces.contains(MOD_BUS_EVENT)) return true;
            for (String i : info.interfaces) if (modBusEvent(i, hierarchy, shim)) return true;
            type = info.superName;
        }
        return false;
    }
}
