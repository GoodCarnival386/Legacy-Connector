package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Entity members of 1.14 and 1.15 that later versions reshaped (batch 21): a mod's call, override or field access of the old shape finds its row. */
class EntityMembers1152Test {
    private static final String MC = "net/minecraft/", ENTITY = MC + "world/entity/", HELPER = "EntityMembers1152.";
    private static final List<String> OLD = List.of("1.14.4", "1.15.2");

    private static ClassNode migrate(String source, String superName, MethodNode m) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V1_8;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/Own";
        node.superName = superName;
        m.maxStack = 12;
        m.maxLocals = 12;
        node.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.forSource(source));
        return node;
    }

    private static List<String> calls(MethodNode m) {
        return Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode)
                .map(i -> ((MethodInsnNode) i).owner.replaceAll(".*/", "") + "." + ((MethodInsnNode) i).name).toList();
    }

    /** The calls that one call becomes, made on the mod's own subclass of {@code superName}. */
    private static List<String> call(String source, String superName, String name, String desc) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "f", "()V", null, null);
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "mod/Own", name, desc, false));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        migrate(source, superName, m);
        return calls(m);
    }

    private static void rows(String to, String superName, String name, String desc) {
        for (String source : OLD) assertEquals(List.of(to), call(source, superName, name, desc), source + " " + name);
    }

    private static void field(String superName, String name, String desc, String getter, String setter) {
        for (String source : OLD) for (int opcode : new int[] {Opcodes.GETFIELD, Opcodes.PUTFIELD}) {
            MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "f", "()V", null, null);
            m.instructions.add(new FieldInsnNode(opcode, "mod/Own", name, desc));
            m.instructions.add(new InsnNode(Opcodes.RETURN));
            migrate(source, superName, m);
            assertEquals(List.of(HELPER + (opcode == Opcodes.GETFIELD ? getter : setter)), calls(m), source + " " + name);
        }
    }

    /** The mod's override answers the method the game calls now. */
    private static MethodNode override(String source, String superName, String name, String desc, String now, String nowDesc) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        ClassNode node = migrate(source, superName, m);
        MethodNode bridge = node.methods.stream().filter(x -> x.name.equals(now) && x.desc.equals(nowDesc)).findFirst().orElse(null);
        assertTrue(bridge != null, source + " " + name + desc + ": " + node.methods.stream().map(x -> x.name + x.desc).toList());
        return bridge;
    }

    @Test
    void knockback() {
        String old = "(Lnet/minecraft/world/entity/Entity;FDD)V";
        rows(HELPER + "knockback", ENTITY + "Mob", "knockback", old);
        for (String source : OLD) override(source, ENTITY + "Mob", "knockback", old, "knockback", "(DDD)V");
        override("1.16.5", ENTITY + "Mob", "knockback", "(FDD)V", "knockback", "(DDD)V");
    }

    @Test
    void aFallingBlockThatBroke() {
        String block = MC + "world/level/block/FallingBlock", old = "(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V";
        String now = old.replace(")V", "Lnet/minecraft/world/entity/item/FallingBlockEntity;)V");
        for (String source : OLD) {
            override(source, block, "onBroken", old, "onBrokenAfterFall", now);
            assertTrue(call(source, block, "onBroken", old).contains("Own.onBrokenAfterFall"), call(source, block, "onBroken", old).toString());
        }
    }

    @Test
    void fluidsSaddlesAndBees() {
        rows(HELPER + "checkAndHandleWater", ENTITY + "Mob", "checkAndHandleWater", "(Lorg/kylepitcock/legacyconnector/v1_17_1/migrate/Tag1171;)Z");
        for (String horse : List.of("AbstractHorse", "ZombieHorse")) {
            rows(HELPER + "setSaddled", ENTITY + "animal/horse/" + horse, "setSaddled", "(Z)V");
            rows(HELPER + "canBeSaddled", ENTITY + "animal/horse/" + horse, "canBeSaddled", "()Z");
        }
        rows(HELPER + "setSaddle", ENTITY + "animal/Pig", "setSaddle", "(Z)V");
        rows(HELPER + "makeAngry", ENTITY + "animal/Bee", "makeAngry", "(Lnet/minecraft/world/entity/Entity;)Z");
        rows("Own.setRemainingPersistentAngerTime", ENTITY + "animal/Bee", "setAngerTime", "(I)V");
        String stand = "(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;)Z";
        rows("Own.entityCanStandOn", MC + "world/level/block/state/BlockState", "entityCanStandOn", stand);
    }

    @Test
    void fieldsOfProjectilesAndGoals() {
        field(ENTITY + "projectile/ThrowableProjectile", "inGround", "Z", "inGround", "setInGround");
        field(ENTITY + "projectile/ThrownPotion", "shakeTime", "I", "shakeTime", "setShakeTime");
        for (String goal : List.of("net/minecraft/world/entity/ai/goal/MeleeAttackGoal", "org/kylepitcock/legacyconnector/v1_20_1/migrate/LegacyMeleeAttackGoal"))
            field(goal, "attackTime", "I", "attackTime", "setAttackTime");
    }

    @Test
    void attributesByName() {
        String attributes = "net/minecraft/world/entity/ai/attributes/", instance = "Lnet/minecraft/world/entity/ai/attributes/AttributeInstance;";
        rows("AttributeNames1152.getInstance", attributes + "AttributeMap", "getInstance", "(Ljava/lang/String;)" + instance);
        rows("AttributeNames1152.addAttributeModifier", MC + "world/item/ItemStack", "addAttributeModifier",
                "(Ljava/lang/String;Lnet/minecraft/world/entity/ai/attributes/AttributeModifier;Lnet/minecraft/world/entity/EquipmentSlot;)V");
        for (String source : OLD) {
            MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "f", "()V", null, null);
            m.instructions.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.NEW, attributes + "AttributeMap"));
            m.instructions.add(new InsnNode(Opcodes.DUP));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, attributes + "AttributeMap", "<init>", "()V", false));
            m.instructions.add(new InsnNode(Opcodes.POP));
            for (String name : List.of("ENTITY_GRAVITY", "NAMETAG_DISTANCE")) {
                m.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, "mod/Own", name, "L" + attributes + "Attribute;"));
                m.instructions.add(new InsnNode(Opcodes.POP));
            }
            m.instructions.add(new InsnNode(Opcodes.RETURN));
            migrate(source, ENTITY + "Mob", m);
            assertTrue(calls(m).contains("AttributeNames1152.newMap"), source + calls(m));
            List<String> fields = Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof FieldInsnNode).map(i -> ((FieldInsnNode) i).owner.replaceAll(".*/", "") + "." + ((FieldInsnNode) i).name).toList();
            assertEquals(List.of("Attributes.GRAVITY", "NeoForgeMod.NAMETAG_DISTANCE"), fields, source);
        }
    }
}
