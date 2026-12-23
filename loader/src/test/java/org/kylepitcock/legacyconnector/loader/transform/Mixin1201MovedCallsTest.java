package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import org.objectweb.asm.tree.VarInsnNode;

/** Hooks whose work 1.21.1 does behind another signature or at another place (rows the survey led to), against the real member index. */
class Mixin1201MovedCallsTest implements Opcodes {
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";
    private static final String VARIABLE = "Lorg/spongepowered/asm/mixin/injection/ModifyVariable;";
    private static final String REDIRECT = "Lorg/spongepowered/asm/mixin/injection/Redirect;";
    private static final String ARG = "Lorg/spongepowered/asm/mixin/injection/ModifyArg;";
    private static final String VALUE = "Lcom/llamalad7/mixinextras/injector/ModifyExpressionValue;";
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String POSE = "Lcom/mojang/blaze3d/vertex/PoseStack;";
    private static final String GRAPHICS = "Lnet/minecraft/client/gui/GuiGraphics;";
    private static final String COMPONENT = "Lnet/minecraft/network/chat/Component;";

    @Test
    void aLayersColoursComeFromThePackedOne() {
        String head = "(Lnet/minecraft/client/model/EntityModel;Lnet/minecraft/resources/ResourceLocation;" + POSE
                + "Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;";
        ClassNode n = mixin("net/minecraft/client/renderer/entity/layers/RenderLayer");
        hook(n, ACC_STATIC, "hide", head + "FFF" + CI + ")V", INJECT, "renderColoredCutoutModel" + head + "FFF)V", "HEAD", null);
        run(n);
        MethodNode w = n.methods.stream().filter(m -> m.name.startsWith("hide$")).findFirst().orElseThrow();
        assertEquals(head + "I" + CI + ")V", w.desc);
        assertEquals(List.of("colorRed", "colorGreen", "colorBlue", "hide"), calls(w));
    }

    @Test
    void theNetherPortalStepIsLeftOutForEndPortals() {
        ClassNode n = mixin("net/minecraft/world/entity/Entity");
        hook(n, 0, "stay", "(" + CI + ")V", INJECT, "handleNetherPortal", "INVOKE",
                "Lnet/minecraft/world/entity/Entity;changeDimension(Lnet/minecraft/server/level/ServerLevel;)Lnet/minecraft/world/entity/Entity;");
        run(n);
        MethodNode w = n.methods.stream().filter(m -> m.name.startsWith("stay$")).findFirst().orElseThrow();
        assertTrue(selector(w).startsWith("handlePortal"), selector(w));
        assertEquals("Lnet/minecraft/world/entity/Entity;changeDimension(Lnet/minecraft/world/level/portal/DimensionTransition;)Lnet/minecraft/world/entity/Entity;", at(w, "target"));
        assertEquals(List.of("notInEndPortal", "stay"), calls(w));
    }

    @Test
    void aPlayersAttackIsAskedOfTheLevelsDamageSources() {
        String src = "(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/damagesource/DamageSource;";
        ClassNode n = mixin("net/minecraft/world/entity/player/Player");
        MethodNode h = hook(n, 0, "pierce", "(Lnet/minecraft/world/damagesource/DamageSource;)Lnet/minecraft/world/damagesource/DamageSource;", VALUE, "attack", "INVOKE",
                "Lnet/minecraft/world/damagesource/DamageSource;playerAttack" + src);
        run(n);
        assertEquals("Lnet/minecraft/world/damagesource/DamageSources;playerAttack" + src, at(h, "target"));
    }

    /** Open Parties and Claims' dispenser hook: the captured level and position are the first and third parameter now. */
    @Test
    void aDispensersHookKeepsItsPositionBesideTheNewState() {
        String item = "Lnet/minecraft/core/dispenser/DispenseItemBehavior;", level = "Lnet/minecraft/server/level/ServerLevel;", pos = "Lnet/minecraft/core/BlockPos;";
        ClassNode n = mixin("net/minecraft/world/level/block/DispenserBlock");
        hook(n, 0, "claimed", "(" + item + level + pos + ")" + item, VARIABLE, "dispenseFrom", "INVOKE_ASSIGN",
                "Lnet/minecraft/world/level/block/DispenserBlock;getDispenseMethod(Lnet/minecraft/world/item/ItemStack;)" + item);
        run(n);
        String now = "(" + item + level + "Lnet/minecraft/world/level/block/state/BlockState;" + pos + ")" + item;
        MethodNode w = n.methods.stream().filter(m -> m.desc.equals(now)).findFirst()
                .orElseThrow(() -> new AssertionError(n.methods.stream().map(m -> m.name + m.desc).toList().toString()));
        assertTrue(at(w, "target").contains("getDispenseMethod(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;)"), at(w, "target"));
    }

    @Test
    void whatIsDrawnBesideTheGameKeepsItsPlace() {
        ClassNode n = mixin("net/minecraft/client/renderer/GameRenderer");
        MethodNode totem = hook(n, 0, "totem", "(" + CI + ")V", INJECT, "render", "INVOKE", "Lnet/minecraft/client/renderer/GameRenderer;renderItemActivationAnimation(IIF)V");
        run(n);
        assertEquals("Lnet/minecraft/client/renderer/GameRenderer;renderItemActivationAnimation(" + GRAPHICS + "F)V", at(totem, "target"));

        n = mixin("net/minecraft/client/Minecraft");
        MethodNode toasts = hook(n, 0, "toasts", "(" + CI + ")V", INJECT, "runTick(Z)V", "INVOKE", "Lnet/minecraft/client/gui/components/toasts/ToastComponent;render(" + POSE + ")V");
        run(n);
        assertEquals("Lnet/neoforged/neoforge/client/ClientHooks;fireRenderFramePost(Lnet/minecraft/client/DeltaTracker;)V", at(toasts, "target"));
        assertEquals("runTick(Z)V", selector(toasts));
    }

    @Test
    void aSlotsMarkIsDrawnAfterItsContents() {
        String screen = "net/minecraft/client/gui/screens/inventory/AbstractContainerScreen", slot = "Lnet/minecraft/world/inventory/Slot;";
        ClassNode n = mixin(screen);
        hook(n, 0, "mark", "(" + POSE + slot + CI + ")V", INJECT, "renderSlot(" + POSE + slot + ")V", "INVOKE", "Lnet/minecraft/client/renderer/entity/ItemRenderer;"
                + "renderGuiItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V");
        run(n);
        MethodNode w = n.methods.stream().filter(m -> m.name.startsWith("mark$")).findFirst().orElseThrow();
        assertEquals("renderSlot(" + GRAPHICS + slot + ")V", selector(w));
        assertTrue(at(w, "target").startsWith("L" + screen + ";renderSlotContents("), at(w, "target"));
        assertEquals("AFTER", at(w, "shift"));
    }

    @Test
    void theDebugFlagOfTheCrosshairIsTheOverlaysAnswer() {
        for (String old : List.of(GRAPHICS, POSE)) {
            ClassNode n = mixin("net/minecraft/client/gui/Gui");
            MethodNode h = hook(n, 0, "debug", "(Z)Z", VALUE, "renderCrosshair(" + old + ")V", "FIELD", "Lnet/minecraft/client/Options;renderDebug:Z");
            run(n);
            assertEquals("INVOKE", at(h, "value"));
            assertEquals("Lnet/minecraft/client/gui/components/DebugScreenOverlay;showDebugScreen()Z", at(h, "target"));
            assertEquals("renderCrosshair(" + GRAPHICS + "Lnet/minecraft/client/DeltaTracker;)V", selector(h));
        }
    }

    @Test
    void videoOptionsAreAddedWhereTheListIsFilled() {
        ClassNode n = mixin("net/minecraft/client/gui/screens/options/VideoSettingsScreen");
        MethodNode h = hook(n, 0, "option", "(" + CI + ")V", INJECT, "init()V", "INVOKE", "Lnet/minecraft/client/gui/components/OptionsList;addBig(Lnet/minecraft/client/OptionInstance;)I");
        run(n);
        assertEquals("addOptions()V", selector(h));
        assertEquals("Lnet/minecraft/client/gui/components/OptionsList;addBig(Lnet/minecraft/client/OptionInstance;)V", at(h, "target"));
    }

    @Test
    void aSoundsRangeIsChangedInBothOverloads() {
        String level = "net/minecraft/server/level/ServerLevel", tail = "Lnet/minecraft/sounds/SoundSource;FFJ)V";
        for (String who : List.of("DDD", "Lnet/minecraft/world/entity/Entity;")) {
            String head = "playSeededSound(Lnet/minecraft/world/entity/player/Player;" + who;
            ClassNode n = mixin(level);
            MethodNode h = hook(n, 0, "range", "(D)D", ARG, head + "Lnet/minecraft/sounds/SoundEvent;" + tail, "INVOKE", "Lnet/minecraft/server/players/PlayerList;"
                    + "broadcast(Lnet/minecraft/world/entity/player/Player;DDDDLnet/minecraft/resources/ResourceKey;Lnet/minecraft/network/protocol/Packet;)V");
            h.visibleAnnotations.get(0).values.addAll(List.of("index", 4));
            run(n);
            assertEquals(head + "Lnet/minecraft/core/Holder;" + tail, selector(h));
        }
    }

    /** No row: a value or call hook of a 1.19.2 GUI method that takes no pose stack itself follows the method to its graphics. */
    @Test
    void aGuiMethodsInnerHooksFollowItsGraphics() {
        ClassNode n = mixin("net/minecraft/client/gui/screens/inventory/MerchantScreen");
        MethodNode title = hook(n, 0, "title", "(" + COMPONENT + ")" + COMPONENT, VARIABLE, "renderLabels(" + POSE + "II)V", "INVOKE",
                "Lnet/minecraft/client/gui/Font;width(Lnet/minecraft/network/chat/FormattedText;)I");
        run(n);
        assertEquals("renderLabels(" + GRAPHICS + "II)V", selector(title));

        n = mixin("net/minecraft/client/gui/components/toasts/ToastComponent");
        MethodNode empty = hook(n, 0, "empty", "(Ljava/util/Deque;)Z", REDIRECT, "render(" + POSE + ")V", "INVOKE", "Ljava/util/Deque;isEmpty()Z");
        run(n);
        assertEquals("render(" + GRAPHICS + ")V", selector(empty));
    }

    /** One that does take the pose stack would get the wrong object: it is not moved by that rule. */
    @Test
    void aHookThatTakesThePoseStackIsNotMovedUnchanged() {
        ClassNode n = mixin("net/minecraft/client/gui/components/toasts/ToastComponent");
        hook(n, 0, "empty", "(Ljava/util/Deque;" + POSE + ")Z", REDIRECT, "render(" + POSE + ")V", "INVOKE", "Ljava/util/Deque;isEmpty()Z");
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        for (MethodNode m : n.methods) {
            if (m.visibleAnnotations != null && selector(m).contains("GuiGraphics")) assertTrue(m.desc.contains("GuiGraphics"), m.name + m.desc);
        }
    }

    /** 1.21.1's ItemStack(Holder) is not 1.20.1's ItemStack(CompoundTag): the hook ran for every stack made from an item, with the item for its tag. */
    @Test
    void aStackReadFromItsTagIsNotOneMadeFromAnItem() {
        String tag = "(Lnet/minecraft/nbt/CompoundTag;)V";
        ClassNode n = mixin("net/minecraft/world/item/ItemStack");
        MethodNode h = hook(n, 0, "loaded", "(Lnet/minecraft/nbt/CompoundTag;" + CI + ")V", INJECT, "<init>" + tag, "RETURN", null);
        run(n);
        assertEquals("lc$loaded" + tag, selector(h));
        assertEquals("(Lnet/minecraft/nbt/CompoundTag;" + CI + ")V", h.desc);
        // a selector its author left in Yarn's names
        n = mixin("net/minecraft/world/item/ItemStack");
        h = hook(n, 0, "loaded", "(Lnet/minecraft/nbt/CompoundTag;" + CI + ")V", INJECT, "<init>(Lnet/minecraft/nbt/NbtCompound;)V", "RETURN", null);
        run(n);
        assertEquals("lc$loaded" + tag, selector(h));
    }

    /** The dragon fight was made from a tag up to 1.19.4 and from a record since: hooks of that constructor run on the put-back method, with the tag. */
    @Test
    void aDragonFightReadFromItsTagKeepsItsHook() {
        String args = "(Lnet/minecraft/server/level/ServerLevel;JLnet/minecraft/nbt/CompoundTag;";
        for (String selector : List.of("<init>", "<init>" + args + ")V")) {
            ClassNode n = mixin("net/minecraft/world/level/dimension/end/EndDragonFight");
            MethodNode h = hook(n, 0, "loaded", args + CI + ")V", INJECT, selector, "RETURN", null);
            run(n);
            assertEquals("lc$loaded" + args + ")V", selector(h));
        }
    }

    /** Only a registry's entry class comes out of a holder; no overload takes another type, so the hook is left out and not run with the wrong value. */
    @Test
    void aHolderIsNotConvertedToATypeWithoutARegistry() {
        ClassNode n = mixin("net/minecraft/world/item/ItemStack");
        hook(n, 0, "sound", "(Lnet/minecraft/world/phys/Vec3;" + CI + ")V", INJECT, "<init>(Lnet/minecraft/world/phys/Vec3;)V", "RETURN", null);
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        assertEquals(1, st.repair.dropped, String.valueOf(st.repair.notes));
    }

    private static void run(ClassNode n) {
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        assertEquals(0, st.repair.dropped, String.valueOf(st.repair.notes));
        assertTrue(st.droppedClasses.isEmpty(), String.valueOf(st.dropped));
    }

    private static ClassNode mixin(String target) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "m/HookMixin";
        n.superName = "java/lang/Object";
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        return n;
    }

    /** A handler that answers its first argument (0 for another type), or nothing. */
    private static MethodNode hook(ClassNode n, int access, String name, String desc, String injector, String selector, String point, String target) {
        MethodNode m = new MethodNode(ACC_PRIVATE | access, name, desc, null, null);
        Type ret = Type.getReturnType(desc);
        if (ret.getSort() != Type.VOID) {
            if (Type.getArgumentTypes(desc)[0].equals(ret)) m.instructions.add(new VarInsnNode(ret.getOpcode(ILOAD), access == ACC_STATIC ? 0 : 1));
            else m.instructions.add(new InsnNode(ICONST_0));
        }
        m.instructions.add(new InsnNode(ret.getOpcode(IRETURN)));
        m.maxLocals = 14;
        m.maxStack = 2;
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", point));
        if (target != null) at.values.addAll(List.of("target", target));
        AnnotationNode a = new AnnotationNode(injector);
        boolean list = injector.equals(INJECT) || injector.equals(VALUE);
        a.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(selector)), "at", list ? new ArrayList<Object>(List.of(at)) : at));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        n.methods.add(m);
        return m;
    }

    private static List<String> calls(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode c) out.add(c.name);
        return out;
    }

    private static AnnotationNode injector(MethodNode m) {
        return (m.visibleAnnotations != null && !m.visibleAnnotations.isEmpty() ? m.visibleAnnotations : m.invisibleAnnotations).get(0);
    }

    @SuppressWarnings("unchecked")
    private static String selector(MethodNode m) {
        AnnotationNode a = injector(m);
        return (String) ((List<Object>) a.values.get(a.values.indexOf("method") + 1)).get(0);
    }

    private static String at(MethodNode m, String key) {
        AnnotationNode a = injector(m);
        Object v = a.values.get(a.values.indexOf("at") + 1);
        AnnotationNode at = (AnnotationNode) (v instanceof List<?> l ? l.get(0) : v);
        int i = at.values == null ? -1 : at.values.indexOf(key);
        Object found = i < 0 ? null : at.values.get(i + 1);
        return found instanceof String[] e ? e[1] : (String) found;
    }
}
