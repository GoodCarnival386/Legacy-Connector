package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Hooks whose target 1.21.1 renamed or moved to another class (R, C and M rows of mixin-targets.tsv found by the survey), against the real member index. */
class Mixin1201MovedTargetsTest implements Opcodes {
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";
    private static final String MODIFY_VARIABLE = "Lorg/spongepowered/asm/mixin/injection/ModifyVariable;";
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String MOB_RENDERER = "net/minecraft/client/renderer/entity/MobRenderer", ENTITY_RENDERER = "net/minecraft/client/renderer/entity/EntityRenderer";
    private static final String CONTEXT = "(Lnet/minecraft/client/renderer/entity/EntityRendererProvider$Context;)V";
    private static final String LISTENER = "net/minecraft/client/multiplayer/ClientPacketListener";

    @Test
    void aListsDrawingIsRenderWidget() {
        ClassNode n = mixin("m/ListMixin", "net/minecraft/client/gui/components/AbstractSelectionList");
        MethodNode h = handler(n, 0, "before", "(Lnet/minecraft/client/gui/GuiGraphics;IIF" + CI + ")V", INJECT, "render");
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, String.valueOf(st.repair.notes));
        assertTrue(selector(h).startsWith("renderWidget"), selector(h));
    }

    @Test
    void leashHooksMoveToTheEntityRenderer() {
        // the mixin extends its target's parent, which is its target now: Mixin refuses that, so the mixin extends Object
        ClassNode n = mixin("m/LeashMixin", MOB_RENDERER);
        n.superName = ENTITY_RENDERER;
        MethodNode init = new MethodNode(ACC_PROTECTED, "<init>", CONTEXT, null, null);
        init.instructions.add(new VarInsnNode(ALOAD, 0));
        init.instructions.add(new VarInsnNode(ALOAD, 1));
        init.instructions.add(new MethodInsnNode(INVOKESPECIAL, ENTITY_RENDERER, "<init>", CONTEXT, false));
        // and a field of its own, set where the compiler puts initialisers
        n.fields.add(new FieldNode(ACC_PRIVATE, "own", "I", null, null));
        init.instructions.add(new VarInsnNode(ALOAD, 0));
        init.instructions.add(new InsnNode(ICONST_1));
        init.instructions.add(new FieldInsnNode(PUTFIELD, "m/LeashMixin", "own", "I"));
        init.instructions.add(new InsnNode(RETURN));
        n.methods.add(init);
        MethodNode h = handler(n, ACC_STATIC, "sag", "(F)F", MODIFY_VARIABLE, "addVertexPair", "ordinal", 1);
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, String.valueOf(st.repair.notes));
        assertTrue(st.droppedClasses.isEmpty(), String.valueOf(st.dropped));
        assertEquals(List.of(Type.getObjectType(ENTITY_RENDERER)), n.invisibleAnnotations.get(0).values.get(1));
        assertEquals("java/lang/Object", n.superName);
        List<String> ops = new ArrayList<>();
        for (AbstractInsnNode i : init.instructions) ops.add(i instanceof MethodInsnNode mi ? mi.owner + mi.desc : String.valueOf(i.getOpcode()));
        assertEquals(List.of("25", "java/lang/Object()V", "25", "4", "181", "177"), ops);
        assertTrue(selector(h).startsWith("addVertexPair"));
    }

    @Test
    void theClientListenersCleanupIsClose() {
        ClassNode n = mixin("m/ListenerMixin", LISTENER);
        MethodNode end = handler(n, 0, "end", "(" + CI + ")V", INJECT, "cleanup");
        MethodNode light = handler(n, 0, "light", "(IILnet/minecraft/network/protocol/game/ClientboundLightUpdatePacketData;" + CI + ")V", INJECT, "queueLightUpdate");
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, String.valueOf(st.repair.notes));
        assertTrue(selector(end).startsWith("close"), selector(end));
        assertTrue(selector(light).startsWith("applyLightData"), selector(light));
    }

    @Test
    void theWorldNameComesFromItsStorageAccess() {
        String old = "(Ljava/lang/String;Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;Lnet/minecraft/server/packs/repository/PackRepository;"
                + "Lnet/minecraft/server/WorldStem;";
        ClassNode n = mixin("m/LoadMixin", "net/minecraft/client/Minecraft");
        handler(n, 0, "loading", old + CI + ")V", INJECT, "doWorldLoad" + old + ")V");
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, String.valueOf(st.repair.notes));
        MethodNode w = n.methods.stream().filter(m -> m.name.equals("loading$mcc1201")).findFirst().orElse(null);
        assertNotNull(w, String.valueOf(st.repair.notes));
        boolean named = false;
        for (AbstractInsnNode i : w.instructions) named |= i instanceof MethodInsnNode mi && mi.name.equals("levelIdOf");
        assertTrue(named);
    }

    @Test
    void theSplashEffectsArriveAsTheListTheyWere() {
        String potion = "net/minecraft/world/entity/projectile/ThrownPotion", old = "(Ljava/util/List;Lnet/minecraft/world/entity/Entity;";
        ClassNode n = mixin("m/SplashMixin", potion);
        handler(n, 0, "splash", old + CI + ")V", INJECT, "applySplash" + old + ")V");
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, String.valueOf(st.repair.notes));
        MethodNode w = n.methods.stream().filter(m -> m.name.equals("splash$mcc1201")).findFirst().orElse(null);
        assertNotNull(w, String.valueOf(st.repair.notes));
        assertTrue(w.desc.startsWith("(Ljava/lang/Iterable;Lnet/minecraft/world/entity/Entity;"), w.desc);
        boolean listed = false;
        for (AbstractInsnNode i : w.instructions) listed |= i instanceof MethodInsnNode mi && mi.name.equals("effectList");
        assertTrue(listed);
    }


    private static final String MIGRATE = "org/kylebeep/legacyconnector/v1_20_1/migrate/";

    /** Ad Astra draws its own clouds: with the game's builder of them, and with the view matrix, which the pose stack held. */
    @Test
    void ownCloudsAreBuiltAndTurnedWithTheCamera() {
        String renderer = "net/minecraft/client/renderer/LevelRenderer", pose = "Lcom/mojang/blaze3d/vertex/PoseStack;", matrix = "Lorg/joml/Matrix4f;";
        String build = "(L" + MIGRATE + "CompatBufferBuilder;DDDLnet/minecraft/world/phys/Vec3;)Lcom/mojang/blaze3d/vertex/MeshData;";
        ClassNode n = mixin("m/CloudMixin", renderer);
        MethodNode shadow = new MethodNode(ACC_PROTECTED | ACC_ABSTRACT, "buildClouds", build, null, null);
        shadow.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        n.methods.add(shadow);
        MethodNode h = handler(n, 0, "clouds", "(" + pose + matrix + "FDDD" + CI + ")V", INJECT, "renderClouds(" + pose + matrix + "FDDD)V");
        AbstractInsnNode end = h.instructions.getLast();
        for (AbstractInsnNode i : new AbstractInsnNode[] {new VarInsnNode(ALOAD, 0), new InsnNode(ACONST_NULL), new InsnNode(DCONST_0), new InsnNode(DCONST_0), new InsnNode(DCONST_0),
                new InsnNode(ACONST_NULL), new MethodInsnNode(INVOKEVIRTUAL, n.name, "buildClouds", build, false), new InsnNode(POP)}) h.instructions.insertBefore(end, i);
        h.maxStack = 9;
        h.maxLocals = 11;
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, String.valueOf(st.repair.notes));
        assertEquals(List.of("buildClouds(Lcom/mojang/blaze3d/vertex/Tesselator;DDDLnet/minecraft/world/phys/Vec3;)Lcom/mojang/blaze3d/vertex/MeshData;"), callsTo(h, n.name));
        MethodNode wrapper = injector(n);
        assertEquals("renderClouds(" + pose + matrix + matrix + "FDDD)V", selector(wrapper));
        assertEquals(List.of("cameraPose(" + matrix + ")" + pose), callsTo(wrapper, MIGRATE + "MixinTargetClientCompat"));
    }

    /** Draconic Evolution wrote the creative slot packet itself, to send the whole tag: the stream codec does. A hook that calls its mod is still reported. */
    @Test
    void aWholeStackInTheCreativeSlotPacketIsCovered() {
        String packet = "net/minecraft/network/protocol/game/ServerboundSetCreativeModeSlotPacket", buf = "net/minecraft/network/FriendlyByteBuf";
        for (boolean own : new boolean[] {false, true}) {
            ClassNode n = mixin("m/SlotMixin" + own, packet);
            String stack = "Lnet/minecraft/world/item/ItemStack;";
            n.fields.add(shadow(new FieldNode(ACC_PRIVATE, "slotNum", "I", null, null)));
            n.fields.add(shadow(new FieldNode(ACC_PRIVATE, "itemStack", stack, null, null)));
            MethodNode h = handler(n, 0, "write", "(L" + buf + ";" + CI + ")V", INJECT, "write(L" + buf + ";)V");
            AbstractInsnNode end = h.instructions.getLast();
            for (AbstractInsnNode i : new AbstractInsnNode[] {new VarInsnNode(ALOAD, 1), new VarInsnNode(ALOAD, 0), new FieldInsnNode(GETFIELD, n.name, "slotNum", "I"),
                    new MethodInsnNode(INVOKEVIRTUAL, buf, "writeShort", "(I)Lio/netty/buffer/ByteBuf;", false), new InsnNode(POP)}) h.instructions.insertBefore(end, i);
            for (AbstractInsnNode i : new AbstractInsnNode[] {new VarInsnNode(ALOAD, 0), new FieldInsnNode(GETFIELD, n.name, "itemStack", stack), new InsnNode(POP)}) h.instructions.insertBefore(end, i);
            if (own) h.instructions.insertBefore(end, new MethodInsnNode(INVOKESTATIC, "m/Mod", "sent", "()V", false));
            Mixin1201.Stats st = run(n);
            assertEquals(own ? 0 : 1, st.repair.covered, String.valueOf(st.repair.notes));
            assertEquals(own ? 1 : 0, st.repair.dropped, String.valueOf(st.repair.notes));
        }
    }

    private static FieldNode shadow(FieldNode f) {
        f.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        return f;
    }

    /** The one method that carries the injector: the handler, or the wrapper that rebuilds its arguments. */
    private static MethodNode injector(ClassNode n) {
        return n.methods.stream().filter(m -> m.visibleAnnotations != null && m.visibleAnnotations.stream().anyMatch(a -> a.desc.equals(INJECT))).findFirst().orElseThrow();
    }

    private static List<String> callsTo(MethodNode m, String owner) {
        List<String> calls = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode c && c.owner.equals(owner)) calls.add(c.name + c.desc);
        return calls;
    }

    @Test
    void aMixinOfAClassWithAStandInBelowItAppliesToTheClass() {
        // the mods' own goals extend the layer's LegacyMeleeAttackGoal; the game's are MeleeAttackGoals, so a mixin of the class belongs there
        String standIn = "org/kylebeep/legacyconnector/v1_20_1/migrate/LegacyMeleeAttackGoal", goal = "net/minecraft/world/entity/ai/goal/MeleeAttackGoal";
        ClassNode n = mixin("m/GoalMixin", standIn);
        handler(n, 0, "canStart", "(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V", INJECT, "canUse()Z");
        Mixin1201.Stats st = run(n);
        assertTrue(st.droppedClasses.isEmpty(), String.valueOf(st.dropped));
        assertEquals(0, st.repair.dropped, String.valueOf(st.repair.notes));
        assertEquals(List.of(goal), Mixin1201.targetsOf(n));

        // one that takes the stand-in itself would get the wrong type there: it stays a counted loss
        ClassNode own = mixin("m/OwnMixin", standIn);
        handler(own, 0, "tick", "(" + CI + ")V", INJECT, "tick()V");
        own.fields.add(new FieldNode(ACC_PRIVATE, "other", "L" + standIn + ";", null, null));
        assertEquals(java.util.Set.of("m/OwnMixin"), java.util.Set.copyOf(run(own).droppedClasses));
    }

    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";

    @Test
    void hooksOfTheArmourLayersDrawGetTheItemAndColours() {
        String layer = "net/minecraft/client/renderer/entity/layers/HumanoidArmorLayer";
        String old = "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/item/ArmorItem;"
                + "Lnet/minecraft/client/model/Model;ZFFFLnet/minecraft/resources/ResourceLocation;";
        String now = "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/model/Model;I"
                + "Lnet/minecraft/resources/ResourceLocation;";
        ClassNode n = mixin("m/ArmourMixin", layer);
        handler(n, 0, "piece", old + CI + ")V", INJECT, "renderModel" + old + ")V", "cancellable", true);
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, String.valueOf(st.repair.notes));
        MethodNode w = n.methods.stream().filter(m -> m.name.equals("piece$mcc1201")).findFirst().orElse(null);
        assertNotNull(w, String.valueOf(st.repair.notes));
        assertEquals(now + CI + ")V", w.desc);
        List<String> helpers = new ArrayList<>();
        for (AbstractInsnNode i : w.instructions) if (i instanceof MethodInsnNode mi && mi.getOpcode() == INVOKESTATIC) helpers.add(mi.name);
        assertEquals(List.of("item", "inner", "colorRed", "colorGreen", "colorBlue"), helpers);

        // a hook of the draw inside it moves with it: the call's own shape follows the packed colour
        ClassNode draw = mixin("m/DrawMixin", layer);
        MethodNode h = handler(draw, 0, "type", "(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/RenderType;",
                "Lorg/spongepowered/asm/mixin/injection/Redirect;", "renderModel" + old + ")V");
        AnnotationNode at = (AnnotationNode) h.visibleAnnotations.get(0).values.get(3);
        at.values = new ArrayList<>(List.of("value", "INVOKE", "target",
                "Lnet/minecraft/client/renderer/RenderType;armorCutoutNoCull(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/RenderType;"));
        st = run(draw);
        assertEquals(0, st.repair.dropped, String.valueOf(st.repair.notes));
        assertEquals("renderModel" + now + ")V", selector(h));
    }

    @Test
    void aPointAtACallWhoseRegistryValueIsAHolderNowStays() {
        String living = "net/minecraft/world/entity/LivingEntity";
        ClassNode n = mixin("m/EventMixin", living);
        MethodNode h = handler(n, 0, "hurt", "(" + CIR + ")V", INJECT, "hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z");
        AnnotationNode at = (AnnotationNode) ((List<?>) h.visibleAnnotations.get(0).values.get(3)).get(0);
        at.values = new ArrayList<>(List.of("value", "INVOKE", "target", "L" + living + ";gameEvent(Lnet/minecraft/world/level/gameevent/GameEvent;)V"));
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.atDropped, String.valueOf(st.repair.notes));
        assertEquals("L" + living + ";gameEvent(Lnet/minecraft/core/Holder;)V", at.values.get(3));
    }

    @Test
    void hooksOfTheShotAndThePoseBoxLandInTheMethodsPutBack() {
        String entity = "Lnet/minecraft/world/entity/LivingEntity;", shot = "Lnet/minecraft/world/entity/projectile/Projectile;";
        for (String mob : List.of("net/minecraft/world/entity/monster/Pillager", "net/minecraft/world/entity/monster/piglin/Piglin")) {
            ClassNode n = mixin("m/ShotMixin", mob);
            String old = "(" + entity + "Lnet/minecraft/world/item/ItemStack;" + shot + "F";
            MethodNode h = handler(n, 0, "aim", old + CI + ")V", INJECT, "shootCrossbowProjectile" + old + ")V", "cancellable", true);
            MethodNode r = handler(n, 0, "inner", "(L" + mob + ";" + entity + entity + shot + "FF)V", "Lorg/spongepowered/asm/mixin/injection/Redirect;",
                    "shootCrossbowProjectile" + old + ")V");
            String call = "L" + mob + ";shootCrossbowProjectile(" + entity + entity + shot + "FF)V";
            ((AnnotationNode) r.visibleAnnotations.get(0).values.get(3)).values = new ArrayList<>(List.of("value", "INVOKE", "target", call));
            Mixin1201.Stats st = run(n);
            assertEquals(0, st.repair.dropped + st.repair.atDropped, String.valueOf(st.repair.notes));
            assertEquals("shootCrossbowProjectile" + old + ")V", selector(h));
            assertEquals(call, ((AnnotationNode) r.visibleAnnotations.get(0).values.get(3)).values.get(3));
        }
        ClassNode box = mixin("m/BoxMixin", "net/minecraft/world/entity/Entity");
        handler(box, 0, "turn", "(Lnet/minecraft/world/entity/Pose;" + CIR + ")V", INJECT, "getBoundingBoxForPose", "cancellable", true);
        Mixin1201.Stats st = run(box);
        assertEquals(0, st.repair.dropped, String.valueOf(st.repair.notes));
    }

    @Test
    void hooksOfAnItemsFoodAndOfIdsStay() {
        ClassNode n = mixin("m/FoodMixin", "net/minecraft/world/item/Item");
        MethodNode edible = handler(n, 0, "edible", "(" + CIR + ")V", INJECT, "isEdible", "cancellable", true);
        MethodNode food = handler(n, 0, "food", "(" + CIR + ")V", INJECT, "getFoodProperties", "cancellable", true);
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, String.valueOf(st.repair.notes));
        assertTrue(selector(edible).startsWith("isEdible"), selector(edible));
        // Item also inherits getFoodProperties(stack, entity) from NeoForge's extension: the name alone means the put-back one
        assertTrue(st.addedNodes.isEmpty() && selector(food).matches("getFoodProperties(\\(\\).*)?"), selector(food));

        ClassNode id = mixin("m/IdMixin", "net/minecraft/resources/ResourceLocation");
        handler(id, 0, "rename", "(Ljava/lang/String;Ljava/lang/String;Lorg/kylebeep/legacyconnector/v1_20_1/migrate/ResourceLocationDummy;" + CI + ")V", INJECT,
                "<init>(Ljava/lang/String;Ljava/lang/String;Lnet/minecraft/resources/ResourceLocation$Dummy;)V");
        ((AnnotationNode) ((List<?>) id.methods.get(0).visibleAnnotations.get(0).values.get(3)).get(0)).values = new ArrayList<>(List.of("value", "TAIL"));
        st = run(id);
        assertEquals(0, st.repair.dropped, String.valueOf(st.repair.notes));
        assertTrue(id.methods.stream().anyMatch(m -> m.name.equals("rename$mcc1201") && m.desc.equals("(Ljava/lang/String;Ljava/lang/String;" + CI + ")V")));
    }

    @Test
    void hooksThatUseAPutBackDrawHelperOrARenamedFieldStay() {
        String pose = "Lcom/mojang/blaze3d/vertex/PoseStack$Pose;", consumer = "Lcom/mojang/blaze3d/vertex/VertexConsumer;";
        ClassNode shadow = mixin("m/ShadowMixin", "net/minecraft/client/renderer/entity/EntityRenderDispatcher");
        helper(shadow, "shadowVertex", "(" + pose + consumer + "FFFFFF)V");
        ClassNode bobber = mixin("m/BobberMixin", "net/minecraft/client/renderer/entity/FishingHookRenderer");
        helper(bobber, "vertex", "(" + consumer + "Lorg/joml/Matrix4f;Lorg/joml/Matrix3f;IFIII)V");
        for (ClassNode n : List.of(shadow, bobber)) {
            Mixin1201.Stats st = run(n);
            assertEquals(0, st.repair.dropped, String.valueOf(st.repair.notes));
            assertTrue(n.methods.stream().anyMatch(m -> m.name.equals("use") && m.visibleAnnotations != null), String.valueOf(st.repair.notes));
        }

        ClassNode cure = mixin("m/CureMixin", "net/minecraft/world/entity/LivingEntity");
        MethodNode h = handler(cure, 0, "cured", "(Lnet/minecraft/world/item/ItemStack;" + CIR + ")V", INJECT, "curePotionEffects");
        Mixin1201.Stats st = run(cure);
        assertEquals(0, st.repair.dropped, String.valueOf(st.repair.notes));
        MethodNode w = cure.methods.stream().filter(m -> m.name.equals("cured$mcc1201")).findFirst().orElseThrow();
        assertEquals("(Lnet/neoforged/neoforge/common/EffectCure;" + CIR + ")V", w.desc);
        assertTrue(selector(w).startsWith("removeEffectsCuredBy"), selector(w) + h.name);
        assertEquals("lastSentMovement", Mc1201Tables.get().renamedMember("net/minecraft/server/level/ServerEntity", "ap", ":Lnet/minecraft/world/phys/Vec3;"));
    }

    /** A static shadow and a handler at the head of a method without parameters that calls it. */
    private static void helper(ClassNode n, String name, String desc) {
        MethodNode s = new MethodNode(ACC_PRIVATE | ACC_STATIC, name, desc, null, null);
        s.instructions.add(new InsnNode(RETURN));
        s.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        n.methods.add(s);
        MethodNode h = handler(n, 0, "use", "(" + CI + ")V", INJECT, "toString");
        h.visibleAnnotations.get(0).values.set(1, new ArrayList<Object>(List.of("<init>")));
        org.objectweb.asm.tree.InsnList il = new org.objectweb.asm.tree.InsnList();
        for (Type t : Type.getArgumentTypes(desc)) il.add(new InsnNode(t.getSort() >= Type.ARRAY ? ACONST_NULL : t.getSort() == Type.FLOAT ? FCONST_0 : ICONST_0));
        il.add(new MethodInsnNode(INVOKESTATIC, n.name, name, desc, false));
        h.instructions.insert(il);
        h.maxStack = 10;
        ((AnnotationNode) ((List<?>) h.visibleAnnotations.get(0).values.get(3)).get(0)).values = new ArrayList<>(List.of("value", "RETURN"));
    }

    private static Mixin1201.Stats run(ClassNode n) {
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        return st;
    }

    /** Methods 1.21.1 moved off the class (the leash tick, the jukebox's song player, the respawn search): hooks land in the old ones the layer runs. */
    @Test
    void hooksOfMethodsTheLayerStillRunsStay() {
        String jukebox = "net/minecraft/world/level/block/entity/JukeboxBlockEntity", mob = "net/minecraft/world/entity/Mob";
        String find = "Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;FZZ";
        String[][] cases = {{jukebox, "startPlaying()V", CI, "lc$startPlaying"}, {jukebox, "stopPlaying()V", CI, "lc$stopPlaying"},
                {mob, "tickLeash", CI, "lc$leashEnds"}, {"net/minecraft/world/entity/PathfinderMob", "tickLeash", CI, "lc$leashPull"},
                {"net/minecraft/world/entity/player/Player", "findRespawnPositionAndUseSpawnBlock", find + CIR, "lc$findRespawn"}};
        for (String[] c : cases) {
            ClassNode n = mixin("m/HookMixin", c[0]);
            handler(n, c[2].endsWith(CIR) ? ACC_STATIC : 0, "hook", "(" + c[2] + ")V", INJECT, c[1]);
            Mixin1201.Stats st = run(n);
            assertEquals(0, st.repair.dropped, c[1] + st.repair.notes);
            assertTrue(n.methods.stream().anyMatch(m -> m.visibleAnnotations != null && !m.visibleAnnotations.isEmpty() && INJECT.equals(m.visibleAnnotations.get(0).desc) && selector(m).startsWith(c[3])), c[1] + st.repair.notes);
        }

        ClassNode pull = mixin("m/PullMixin", "net/minecraft/world/entity/PathfinderMob");
        AnnotationNode at = at(handler(pull, 0, "afterEnds", "(" + CI + ")V", INJECT, "tickLeash"), "Lnet/minecraft/world/entity/Mob;tickLeash()V");
        assertEquals(0, run(pull).repair.dropped);
        assertEquals("Lorg/kylebeep/legacyconnector/v1_20_1/migrate/LegacyLeash$Ends;lc$leashEnds()V", at.values.get(3));

        ClassNode frame = mixin("m/FrameMixin", "net/minecraft/client/renderer/GameRenderer");
        at = at(handler(frame, 0, "frame", "(FJZ" + CI + ")V", INJECT, "render"), "Lnet/minecraft/client/Minecraft;getDeltaFrameTime()F");
        assertEquals(0, run(frame).repair.dropped);
        assertEquals("Lnet/minecraft/client/DeltaTracker;getGameTimeDeltaTicks()F", at.values.get(3));
    }

    /** Path evaluators got the level; since 1.20.5 a context holds it. Hooks with and without the mob, on evaluators that declare or inherit the method. */
    @Test
    void hooksOfPathEvaluatorsGetTheLevelOfTheContext() {
        String getter = "Lnet/minecraft/world/level/BlockGetter;III", mob = "Lnet/minecraft/world/entity/Mob;", type = ")Lnet/minecraft/world/level/pathfinder/PathType;";
        for (String c : new String[] {"Walk", "Fly", "Swim"}) {
            for (String[] shape : new String[][] {{getter + mob, "getPathTypeOfMob("}, {getter, "getPathType("}}) {
                ClassNode n = mixin("m/PathMixin", "net/minecraft/world/level/pathfinder/" + c + "NodeEvaluator");
                handler(n, 0, "hook", "(" + shape[0] + CIR + ")V", INJECT, "getBlockPathType(" + shape[0] + type);
                Mixin1201.Stats st = run(n);
                assertEquals(0, st.repair.dropped, c + st.repair.notes);
                assertTrue(n.methods.stream().anyMatch(m -> m.visibleAnnotations != null && !m.visibleAnnotations.isEmpty() && INJECT.equals(m.visibleAnnotations.get(0).desc)
                        && selector(m).startsWith(shape[1]) && m.desc.startsWith("(Lnet/minecraft/world/level/pathfinder/PathfindingContext;III")), c + shape[1] + st.repair.notes);
            }
        }
    }

    /** The curse questions (put back by the layer), an ingredient that is a test now, and a @ModifyArg whose selector names no parameters. */
    @Test
    @SuppressWarnings("unchecked")
    void cursesTemptationsAndCuresKeepTheirHooks() {
        String helper = "net/minecraft/world/item/enchantment/EnchantmentHelper", stack = "Lnet/minecraft/world/item/ItemStack;";
        for (String c : new String[] {"hasBindingCurse", "hasVanishingCurse"}) {
            ClassNode n = mixin("m/CurseMixin", helper);
            handler(n, ACC_STATIC, "hook", "(" + stack + CIR + ")V", INJECT, c);
            Mixin1201.Stats st = run(n);
            assertEquals(0, st.repair.dropped, c + st.repair.notes);
            assertTrue(hooks(n, INJECT, "lc$" + c + "("), c + st.repair.notes);
        }
        for (String c : new String[] {"axolotl/Axolotl", "frog/Frog"}) {
            ClassNode n = mixin("m/TemptMixin", "net/minecraft/world/entity/animal/" + c + "Ai");
            handler(n, ACC_STATIC, "hook", "(" + CIR + ")V", INJECT, "getTemptations()Lnet/minecraft/world/item/crafting/Ingredient;");
            Mixin1201.Stats st = run(n);
            assertEquals(0, st.repair.dropped, c + st.repair.notes);
            assertTrue(n.methods.stream().anyMatch(m -> m.visibleAnnotations != null && !m.visibleAnnotations.isEmpty()
                    && selector(m).endsWith("getTemptations()Ljava/util/function/Predicate;")), c + st.repair.notes);
        }
        String effect = "Lnet/minecraft/world/effect/MobEffectInstance;";
        ClassNode n = mixin("m/CureMixin", "net/minecraft/world/entity/LivingEntity");
        MethodNode h = handler(n, 0, "hook", "(" + effect + ")" + effect, "Lorg/spongepowered/asm/mixin/injection/ModifyArg;", "curePotionEffects");
        at(h, "Lnet/minecraft/world/entity/LivingEntity;onEffectRemoved(" + effect + ")V");
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, st.repair.notes.toString());
        assertTrue(hooks(n, "Lorg/spongepowered/asm/mixin/injection/ModifyArg;", "removeEffectsCuredBy("), st.repair.notes.toString());

        // the same with a value it shares with another hook of the mixin, as a second parameter
        n = mixin("m/CureShareMixin", "net/minecraft/world/entity/LivingEntity");
        h = handler(n, 0, "hook", "(" + effect + "Lcom/llamalad7/mixinextras/sugar/ref/LocalRef;)" + effect, "Lorg/spongepowered/asm/mixin/injection/ModifyArg;", "curePotionEffects");
        at(h, "Lnet/minecraft/world/entity/LivingEntity;onEffectRemoved(" + effect + ")V");
        AnnotationNode share = new AnnotationNode("Lcom/llamalad7/mixinextras/sugar/Share;");
        share.values = new ArrayList<>(List.of("value", "removed"));
        h.invisibleParameterAnnotations = new List[] {null, new ArrayList<>(List.of(share))};
        st = run(n);
        assertEquals(0, st.repair.dropped, st.repair.notes.toString());
        assertTrue(hooks(n, "Lorg/spongepowered/asm/mixin/injection/ModifyArg;", "removeEffectsCuredBy("), st.repair.notes.toString());
    }

    /** A hook around BlockState.use runs around both calls 1.21.1 makes for it, whichever way its target is written. */
    @Test
    @SuppressWarnings("unchecked")
    void hooksAroundABlocksUseRunAroundBothCalls() {
        String args = "(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)"
                + "Lnet/minecraft/world/InteractionResult;";
        for (String target : new String[] {"Lnet/minecraft/world/level/block/state/BlockState;use" + args, "net/minecraft/world/level/block/state/BlockState.use" + args}) {
            ClassNode n = mixin("m/UseMixin", "net/minecraft/server/level/ServerPlayerGameMode");
            MethodNode h = handler(n, 0, "hook", "(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;"
                    + "Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;" + CIR + ")V", INJECT, "useItemOn(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/level/Level;"
                    + "Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;");
            at(h, target);
            Mixin1201.Stats st = run(n);
            assertEquals(0, st.repair.dropped, target + st.repair.notes);
            assertTrue(!h.visibleAnnotations.isEmpty(), target + st.repair.notes);
            List<Object> points = (List<Object>) h.visibleAnnotations.get(0).values.get(3);
            assertEquals(2, points.size(), st.repair.notes.toString());
            assertTrue(points.toString().length() > 0 && ((AnnotationNode) points.get(0)).values.toString().contains("useItemOn(")
                    && ((AnnotationNode) points.get(1)).values.toString().contains("useWithoutItem("), st.repair.notes.toString());
        }
    }

    /** Whether a handler with that injector annotation names a method starting so. */
    private static boolean hooks(ClassNode n, String injector, String start) {
        return n.methods.stream().anyMatch(m -> m.visibleAnnotations != null && !m.visibleAnnotations.isEmpty() && injector.equals(m.visibleAnnotations.get(0).desc)
                && selector(m).startsWith(start));
    }

    /** 1.21.1 keeps LivingEntity.eat(level, stack) but eats through eat(level, stack, food): hooks of the old one go there, whatever their shape. */
    @Test
    void hooksOfEatingGoToTheMethodTheGameCalls() {
        String level = "Lnet/minecraft/world/level/Level;", stack = "Lnet/minecraft/world/item/ItemStack;", living = "Lnet/minecraft/world/entity/LivingEntity;";
        String old = "eat(" + level + stack + ")" + stack, now = "eat(" + level + stack + "Lnet/minecraft/world/food/FoodProperties;)" + stack;
        ClassNode n = mixin("m/EatMixin", "net/minecraft/world/entity/LivingEntity");
        handler(n, 0, "eaten", "(" + level + stack + CIR + ")V", INJECT, old);
        handler(n, 0, "swapped", "(" + stack + ")" + stack, "Lorg/spongepowered/asm/mixin/injection/ModifyVariable;", old, "argsOnly", true);
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, () -> "" + st.repair.notes);
        assertTrue(hooks(n, INJECT, now), () -> "" + st.repair.notes);
        assertTrue(hooks(n, "Lorg/spongepowered/asm/mixin/injection/ModifyVariable;", now), () -> "" + st.repair.notes);
    }

    /** Nothing in 1.21.1 calls Enchantment.canEnchant(stack): the item asks isSupportedItem(stack), and so do the hooks. */
    @Test
    void hooksOfCanEnchantGoToTheQuestionTheGameAsks() {
        String stack = "Lnet/minecraft/world/item/ItemStack;";
        for (String selector : new String[] {"canEnchant", "canEnchant(" + stack + ")Z"}) {
            ClassNode n = mixin("m/EnchantMixin", "net/minecraft/world/item/enchantment/Enchantment");
            handler(n, 0, "canEnchant", "(" + stack + CIR + ")V", INJECT, selector);
            handler(n, 0, "also", "(Z" + stack + ")Z", "Lcom/llamalad7/mixinextras/injector/ModifyReturnValue;", selector);
            Mixin1201.Stats st = run(n);
            assertEquals(0, st.repair.dropped, () -> "" + st.repair.notes);
            assertTrue(hooks(n, INJECT, "isSupportedItem"), () -> "" + st.repair.notes);
            assertTrue(hooks(n, "Lcom/llamalad7/mixinextras/injector/ModifyReturnValue;", "isSupportedItem"), () -> "" + st.repair.notes);
        }
    }

    /** ModelPart.render hands its cubes one packed colour: a hook of one of the four floats, or of the whole call, still gets and sets them. */
    @Test
    void hooksOfThePartsDrawCallKeepTheFourFloats() {
        String pose = "Lcom/mojang/blaze3d/vertex/PoseStack", buffer = "Lcom/mojang/blaze3d/vertex/VertexConsumer;", part = "Lnet/minecraft/client/model/geom/ModelPart;";
        String render = "render(" + pose + ";" + buffer + "IIFFFF)V", compile = part + "compile(" + pose + "$Pose;" + buffer + "IIFFFF)V";
        ClassNode n = mixin("m/PartMixin", "net/minecraft/client/model/geom/ModelPart");
        MethodNode alpha = handler(n, 0, "alpha", "(F)F", "Lorg/spongepowered/asm/mixin/injection/ModifyArg;", render, "index", 7);
        at(alpha, compile);
        MethodNode whole = handler(n, 0, "whole", "(" + part + pose + "$Pose;" + buffer + "IIFFFF)V", "Lorg/spongepowered/asm/mixin/injection/Redirect;", render);
        at(whole, compile);
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped + st.repair.atDropped, () -> "" + st.repair.notes);
        long moved = n.methods.stream().filter(m -> m.visibleAnnotations != null && !m.visibleAnnotations.isEmpty())
                .filter(m -> String.valueOf(((AnnotationNode) m.visibleAnnotations.get(0).values.get(3)).values.get(3)).endsWith("compile(" + pose + "$Pose;" + buffer + "III)V")).count();
        assertEquals(2, moved, () -> "" + st.repair.notes);
    }

    /** The chunk compiler's draw of a block (Snow! Real Magic! draws what a snow layer covers there) lost Forge 1.19.2's flag; Forge 1.18.2 had no render type. */
    @Test
    void hooksOfTheChunksBlockDrawFollowTheNeoForgeSignature() {
        String shared = "Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/BlockAndTintGetter;"
                + "Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;ZLnet/minecraft/util/RandomSource;Lnet/neoforged/neoforge/client/model/data/ModelData;";
        String type = "Lnet/minecraft/client/renderer/RenderType;";
        String[][] shapes = {{shared + type + "Z", "V", "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;"}, {shared, "Z", CIR}};
        for (String[] s : shapes) {
            ClassNode n = mixin("m/DispatcherMixin", "net/minecraft/client/renderer/block/BlockRenderDispatcher");
            handler(n, 0, "draw", "(" + s[0] + s[2] + ")V", INJECT, "renderBatched(" + s[0] + ")" + s[1], "cancellable", true);
            Mixin1201.Stats st = run(n);
            assertEquals(0, st.repair.dropped, () -> "" + st.repair.notes);
            assertTrue(hooks(n, INJECT, "renderBatched(" + shared + type + ")V"), () -> "" + st.repair.notes);
        }
    }

    /** The crossbow's loadProjectile is put back with its split of the ammunition: hooks of either stay as they are. */
    @Test
    void hooksOfTheCrossbowsLoadingFindThePutBackMethod() {
        String stack = "Lnet/minecraft/world/item/ItemStack;", shooter = "Lnet/minecraft/world/entity/LivingEntity;", operation = "Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;";
        ClassNode n = mixin("m/CrossbowMixin", "net/minecraft/world/item/CrossbowItem");
        handler(n, ACC_STATIC, "load", "(" + shooter + stack + stack + "ZZ" + CIR + ")V", INJECT, "loadProjectile");
        MethodNode split = handler(n, ACC_STATIC, "split", "(" + stack + "I" + operation + shooter + stack + stack + "ZZ)" + stack,
                "Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;", "loadProjectile");
        at(split, stack + "split(I)" + stack);
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped + st.repair.atDropped, () -> "" + st.repair.notes);
        assertTrue(hooks(n, INJECT, "loadProjectile"), () -> "" + st.repair.notes);
        assertTrue(hooks(n, "Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;", "loadProjectile"), () -> "" + st.repair.notes);
    }

    /** 1.16.5's click in a container answered a stack: a hook at its head or end follows it, with the old answer in its callback. */
    @Test
    void hooksOfAContainerClickFollowTheVoidMethod() {
        String click = "(IIILnet/minecraft/world/inventory/ClickType;Lnet/minecraft/world/entity/player/Player;", owner = "net/minecraft/client/multiplayer/MultiPlayerGameMode";
        ClassNode n = mixin("m/ClickMixin", owner);
        handler(n, 0, "click", click + CIR + ")V", INJECT, "L" + owner + ";handleInventoryMouseClick" + click + ")Lnet/minecraft/world/item/ItemStack;", "cancellable", true);
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, () -> "" + st.repair.notes);
        assertTrue(n.methods.stream().anyMatch(m -> m.visibleAnnotations != null && !m.visibleAnnotations.isEmpty() && selector(m).endsWith("handleInventoryMouseClick" + click + ")V")),
                () -> "" + st.repair.notes);
    }

    /** The shears' call of IShearable.onSheared has no fortune argument in 1.21.1: a hook before or after the call stays at it. */
    @Test
    void hooksAtTheShearsCallFollowTheShorterSignature() {
        String stack = "Lnet/minecraft/world/item/ItemStack;", player = "Lnet/minecraft/world/entity/player/Player;";
        String shear = "Lnet/neoforged/neoforge/common/IShearable;onSheared(" + player + stack + "Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;";
        for (String place : new String[] {"INVOKE", "INVOKE_ASSIGN"}) {
            ClassNode n = mixin("m/ShearsMixin", "net/minecraft/world/item/ShearsItem");
            MethodNode h = handler(n, 0, "sheared", "(" + stack + player + "Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/InteractionHand;" + CIR + ")V", INJECT,
                    "interactLivingEntity", "cancellable", true);
            AnnotationNode at = at(h, shear + "I)Ljava/util/List;");
            at.values.set(1, place);
            Mixin1201.Stats st = run(n);
            assertEquals(0, st.repair.dropped + st.repair.atDropped, () -> "" + st.repair.notes);
            assertEquals(shear + ")Ljava/util/List;", at.values.get(3), () -> "" + st.repair.notes);
        }
    }

    /** Mixin drops the whitespace of a selector and of a call's name before reading them ("eat (L...;)V"): so do the tables and the refmap. */
    @Test
    void spacesInASelectorAreNotPartOfTheName() {
        String level = "Lnet/minecraft/world/level/Level;", stack = "Lnet/minecraft/world/item/ItemStack;", living = "Lnet/minecraft/world/entity/LivingEntity;";
        ClassNode n = mixin("m/SpacedMixin", "net/minecraft/world/entity/LivingEntity");
        MethodNode h = handler(n, 0, "eaten", "(" + level + stack + CIR + ")V", INJECT, "eat (" + level + stack + ")" + stack);
        AnnotationNode at = at(h, "Lnet/minecraft/world/entity/LivingEntity;addEatEffect (" + stack + level + living + ")V");
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped + st.repair.unproven, () -> "" + st.repair.notes);
        assertTrue(hooks(n, INJECT, "eat(" + level + stack + "Lnet/minecraft/world/food/FoodProperties;)" + stack), () -> "" + st.repair.notes);
        assertTrue(String.valueOf(at.values.get(3)).endsWith(";addEatEffect(Lnet/minecraft/world/food/FoodProperties;)V"), () -> "" + at.values);
        assertEquals("name=/a b/", org.kylebeep.legacyconnector.loader.transform.mixin1201.Refmaps.spec("name=/a b/"), "a regular expression keeps its spaces");
        assertEquals("/a b/", org.kylebeep.legacyconnector.loader.transform.mixin1201.Refmaps.spec("/a b/"));
    }

    /** Points the (only) @At of an @Inject handler at a call. */
    @SuppressWarnings("unchecked")
    private static AnnotationNode at(MethodNode handler, String call) {
        Object point = handler.visibleAnnotations.get(0).values.get(3);
        AnnotationNode at = point instanceof AnnotationNode one ? one : ((List<AnnotationNode>) point).get(0);
        at.values = new ArrayList<>(List.of("value", "INVOKE", "target", call));
        return at;
    }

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

    /** A handler at HEAD that returns its first argument, or nothing. */
    private static MethodNode handler(ClassNode n, int access, String name, String desc, String injector, String selector, Object... extra) {
        MethodNode m = new MethodNode(ACC_PRIVATE | access, name, desc, null, null);
        Type ret = Type.getReturnType(desc);
        if (ret.getSort() != Type.VOID) m.instructions.add(new VarInsnNode(ret.getOpcode(ILOAD), access == ACC_STATIC ? 0 : 1));
        m.instructions.add(new InsnNode(ret.getOpcode(IRETURN)));
        m.maxLocals = 8;
        m.maxStack = 2;
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "HEAD"));
        AnnotationNode a = new AnnotationNode(injector);
        a.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(selector)), "at", injector.equals(INJECT) ? new ArrayList<Object>(List.of(at)) : at));
        a.values.addAll(List.of(extra));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        n.methods.add(m);
        return m;
    }

    @SuppressWarnings("unchecked")
    private static String selector(MethodNode m) {
        AnnotationNode a = m.visibleAnnotations.get(0);
        return (String) ((List<Object>) a.values.get(a.values.indexOf("method") + 1)).get(0);
    }
}
