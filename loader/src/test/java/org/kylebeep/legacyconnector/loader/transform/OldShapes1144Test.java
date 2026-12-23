package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A 1.13.2/1.14.4 mod's own model, entity or list entry gets the methods 1.21.1 calls: an override whose method a later version renamed takes the new name
 * (mc-members.tsv renames calls only, so a model's getTextures stayed and resolveParents was missing), and what 1.15 made abstract gets a body.
 */
class OldShapes1144Test implements Opcodes {
    private static final String MODEL = "net/minecraft/client/resources/model/UnbakedModel";
    private static final String BAKED = "Lnet/minecraft/client/resources/model/BakedModel;";
    private static final String FN = "Ljava/util/function/Function;";
    private static final String STATE = "Lnet/minecraft/client/resources/model/ModelState;";
    private static final String FORMAT = "Lcom/mojang/blaze3d/vertex/VertexFormat;";
    private static final String ENTITY_MODEL = "net/minecraft/client/model/EntityModel";
    private static final String OLD_ANIM = "(Lnet/minecraft/world/entity/Entity;FFFFFF)V";
    private static final String NEW_ANIM = "(Lnet/minecraft/world/entity/Entity;FFFFF)V";

    private static ClassNode cls(String name, String sup, String... interfaces) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = name;
        n.superName = sup;
        n.interfaces.addAll(java.util.List.of(interfaces));
        return n;
    }

    private static void method(ClassNode c, String name, String desc) {
        MethodNode m = new MethodNode(ACC_PUBLIC, name, desc, null, null);
        Type ret = Type.getReturnType(desc);
        if (ret.getSort() == Type.OBJECT) m.visitInsn(ACONST_NULL);
        else if (ret.getSort() != Type.VOID) m.visitInsn(ICONST_0);
        m.visitInsn(ret.getOpcode(IRETURN));
        m.maxStack = 1;
        m.maxLocals = 1 + Type.getArgumentsAndReturnSizes(desc) / 4;
        c.methods.add(m);
    }

    private static MethodNode find(ClassNode c, String name, String desc) {
        for (MethodNode m : c.methods) if (m.name.equals(name) && m.desc.equals(desc)) return m;
        return null;
    }

    private static boolean calls(MethodNode m, String owner, String name) {
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c && c.owner.equals(owner) && c.name.equals(name)) return true;
        return false;
    }

    private static void migrate(String version, ClassNode... classes) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        for (ClassNode c : classes) h.add(c);
        Mc1201Tables t = Mc1201Tables.loadChain(ForwardStage.chainFrom(version));
        for (ClassNode c : classes) Mc1201Migration.apply(c, h, t);
    }

    @Test
    void aModelsTexturesBecomeResolveParents() {
        for (String version : new String[] {"1.13.2", "1.14.4"}) {
            ClassNode model = cls("test/Model", "java/lang/Object", MODEL);
            method(model, "getTextures", "(" + FN + "Ljava/util/Set;)Ljava/util/Collection;");
            migrate(version, model);
            assertNotNull(find(model, "resolveParents", "(" + FN + ")V"), version);
        }
    }

    @Test
    void bothOldBakesAreBridged() {
        String now = "(Lnet/minecraft/client/resources/model/ModelBaker;" + FN + STATE + ")" + BAKED;
        ClassNode forge28 = cls("test/Model28", "java/lang/Object", MODEL);
        method(forge28, "bake", "(Lnet/minecraft/client/resources/model/ModelBakery;" + FN + STATE + FORMAT + ")" + BAKED);
        migrate("1.14.4", forge28);
        assertNotNull(find(forge28, "bake", now));
        ClassNode forge25 = cls("test/Model25", "java/lang/Object", MODEL);
        method(forge25, "bake", "(" + FN + FN + "Lorg/kylebeep/legacyconnector/v1_14_4/client/model/IModelState1144;Z" + FORMAT + ")" + BAKED);
        migrate("1.13.2", forge25);
        assertEquals(true, calls(find(forge25, "bake", now), "org/kylebeep/legacyconnector/v1_13_2/client/Models1132", "bake"));
    }

    @Test
    void renamedOverridesAreFollowed() {
        ClassNode e = cls("test/Ghost", "net/minecraft/world/entity/PathfinderMob");
        method(e, "makeStepSound", "()Z");
        method(e, "canSee", "(Lnet/minecraft/world/entity/Entity;)Z");
        migrate("1.14.4", e);
        assertNotNull(find(e, "getMovementEmission", "()Lnet/minecraft/world/entity/Entity$MovementEmission;"));
        assertNotNull(find(e, "hasLineOfSight", "(Lnet/minecraft/world/entity/Entity;)Z"));
    }

    @Test
    void aListEntryIsDrawn() {
        ClassNode entry = cls("test/Entry", "net/minecraft/client/gui/components/ObjectSelectionList$Entry");
        method(entry, "render", "(IIIIIIIZF)V");
        migrate("1.14.4", entry);
        assertNotNull(find(entry, "render", "(Lnet/minecraft/client/gui/GuiGraphics;IIIIIIIZF)V"));
        assertNotNull(find(entry, "getNarration", "()Lnet/minecraft/network/chat/Component;"));
    }

    /** A model that only draws gets setupAnim; the subclass of a model that animates keeps its parent's, whichever of the two is translated first. */
    @Test
    void anEntityModelWithoutAnimationGetsOne() {
        ClassNode plain = cls("test/Plain", ENTITY_MODEL);
        method(plain, "render", OLD_ANIM);
        ClassNode child = cls("test/Child", "test/Moving");
        ClassNode moving = cls("test/Moving", ENTITY_MODEL);
        method(moving, "setupAnim", OLD_ANIM);
        migrate("1.14.4", plain, child, moving);
        assertNotNull(find(plain, "setupAnim", NEW_ANIM));
        assertNotNull(find(moving, "setupAnim", NEW_ANIM));
        assertNull(find(child, "setupAnim", NEW_ANIM));
    }

    private static final String LAYER = "org/kylebeep/legacyconnector/";

    @Test
    void aFlowersOwnDurationIsAnsweredInTheEffectList() {
        for (String version : new String[] {"1.14.4", "1.16.5", "1.20.1"}) {
            ClassNode flower = cls("test/Flower", "net/minecraft/world/level/block/FlowerBlock");
            method(flower, "getEffectDuration", "()I");
            migrate(version, flower);
            MethodNode list = find(flower, "getSuspiciousEffects", "()Lnet/minecraft/world/item/component/SuspiciousStewEffects;");
            assertNotNull(list, version);
            assertEquals(true, calls(list, LAYER + "v1_20_1/migrate/FlowerEffects1201", "effects"), version);
            assertEquals(true, flower.interfaces.contains(LAYER + "v1_20_1/migrate/FlowerEffects1201$OldDuration"), version);
        }
    }

    @Test
    void anEntitysLightAndABlockEntitysCacheAreMarked() {
        ClassNode entity = cls("test/Bolt", "net/minecraft/world/entity/Entity");
        method(entity, "getLightColor", "()I");
        ClassNode tile = cls("test/Tile", "net/minecraft/world/level/block/entity/BlockEntity");
        method(tile, "clearCache", "()V");
        migrate("1.14.4", entity, tile);
        assertEquals(true, entity.interfaces.contains(LAYER + "v1_14_4/migrate/EntityLight1144"));
        assertEquals(true, tile.interfaces.contains(LAYER + "v1_16_5/migrate/CachedState1165"));
    }

    @Test
    void aPartThatDrawsItselfAndABlockToRespawnInGetTheNewMethods() {
        ClassNode part = cls("test/Part", "net/minecraft/client/model/geom/ModelPart");
        method(part, "render", "(F)V");
        ClassNode block = cls("test/Plate", "net/minecraft/world/level/block/Block");
        method(block, "isPossibleToRespawnInThis", "()Z");
        migrate("1.14.4", part, block);
        assertNotNull(find(part, "render", "(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"));
        assertNotNull(find(block, "isPossibleToRespawnInThis", "(Lnet/minecraft/world/level/block/state/BlockState;)Z"));
    }

    @Test
    void aPackSourceClassIsOnInANewWorld() {
        ClassNode source = cls("test/Source", "java/lang/Object", "net/minecraft/server/packs/repository/PackSource");
        method(source, "decorate", "(Lnet/minecraft/network/chat/Component;)Lnet/minecraft/network/chat/Component;");
        migrate("1.16.5", source);
        assertNotNull(find(source, "shouldAddAutomatically", "()Z"));
    }

    /** 1.13's and 1.14's pack listed every namespace at once and had no row: the class was left without listResources. */
    @Test
    void anOldPackIsListed() {
        String now = "(Lnet/minecraft/server/packs/PackType;Ljava/lang/String;Ljava/lang/String;Lnet/minecraft/server/packs/PackResources$ResourceOutput;)V";
        for (String version : new String[] {"1.13.2", "1.14.4"}) {
            ClassNode pack = cls("test/Pack", "java/lang/Object", "net/minecraft/server/packs/PackResources");
            method(pack, "getResources", "(Lnet/minecraft/server/packs/PackType;Ljava/lang/String;ILjava/util/function/Predicate;)Ljava/util/Collection;");
            migrate(version, pack);
            assertNotNull(find(pack, "listResources", now), version);
            assertEquals(true, calls(find(pack, "listResources", now), "org/kylebeep/legacyconnector/v1_14_4/migrate/Packs1144", "list"), version);
            assertEquals(true, pack.interfaces.contains("org/kylebeep/legacyconnector/v1_14_4/migrate/Packs1144$Listing"), version);
        }
    }

    @Test
    void anOldResourceManagerAnswersTheNewQuestions() {
        String manager = "net/minecraft/server/packs/resources/ResourceManager", predicate = "Ljava/util/function/Predicate;";
        for (String version : new String[] {"1.13.2", "1.14.4", "1.15.2", "1.16.5", "1.17.1", "1.18.2"}) {
            ClassNode own = cls("test/Manager", "java/lang/Object", manager);
            method(own, "getResources", "(Lnet/minecraft/resources/ResourceLocation;)Ljava/util/List;");
            method(own, "listResources", "(Ljava/lang/String;" + predicate + ")Ljava/util/Collection;");
            migrate(version, own);
            assertNotNull(find(own, "getResourceStack", "(Lnet/minecraft/resources/ResourceLocation;)Ljava/util/List;"), version);
            assertNotNull(find(own, "listResources", "(Ljava/lang/String;" + predicate + ")Ljava/util/Map;"), version);
            assertNotNull(find(own, "listResourceStacks", "(Ljava/lang/String;" + predicate + ")Ljava/util/Map;"), version);
        }
    }
}
