package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

class PrivateAccess1201Test {
    /**
     * A mod minecart reads 1.20.1's {@code this.lSteps} (renamed {@code lerpSteps} in 1.21.1, private in both; Forge's transformer or the mod's own opened
     * it): the read is renamed through the Minecraft class above the mod class, and the jar's access transformer opens the renamed field.
     */
    @Test
    void aRenamedPrivateFieldReadThroughAModSubclassIsRenamedAndOpened() {
        ClassNode cart = new ClassNode();
        cart.version = Opcodes.V17;
        cart.access = Opcodes.ACC_PUBLIC;
        cart.name = "mod/ColonyCart";
        cart.superName = "net/minecraft/world/entity/vehicle/AbstractMinecart";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "steps", "()I", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        FieldInsnNode read = new FieldInsnNode(Opcodes.GETFIELD, cart.name, "lSteps", "I");
        m.instructions.add(read);
        m.instructions.add(new InsnNode(Opcodes.IRETURN));
        cart.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy().add(cart);
        org.junit.jupiter.api.Assumptions.assumeTrue(h.minecraftAncestors(cart.superName).size() > 2, "mc-hierarchy.tsv.gz not on the test classpath");

        Mc1201Migration.apply(cart, h);

        assertEquals("lerpSteps", read.name);
        assertEquals(cart.name, read.owner, "the reference still names the mod class; the JVM finds the field above it");
        assertTrue(PrivateAccess1201.lines(List.of(cart), h).contains("public net.minecraft.world.entity.vehicle.AbstractMinecart lerpSteps"));
    }

    /** Public up to 1.20.1, private in 1.21.1: a mod's own wolf sets its collar on itself, or hands the setter on as a method reference. */
    @Test
    void aClosedMethodCalledThroughAModSubclassIsOpened() {
        String desc = "(Lnet/minecraft/world/item/DyeColor;)V", line = "public net.minecraft.world.entity.animal.Wolf setCollarColor" + desc;
        ClassNode call = wolf(), reference = wolf(), own = wolf();
        call.methods.get(0).instructions.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKEVIRTUAL, call.name, "setCollarColor", desc, false));
        reference.methods.get(0).instructions.add(new org.objectweb.asm.tree.InvokeDynamicInsnNode("accept", "()Ljava/lang/Object;",
                new org.objectweb.asm.Handle(Opcodes.H_INVOKESTATIC, "x/Bootstrap", "make", "()V", false),
                new org.objectweb.asm.Handle(Opcodes.H_INVOKEVIRTUAL, reference.name, "setCollarColor", desc, false)));
        own.methods.get(0).instructions.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKEVIRTUAL, own.name, "setCollarColor", desc, false));
        own.methods.add(new MethodNode(Opcodes.ACC_PUBLIC, "setCollarColor", desc, null, null));
        org.junit.jupiter.api.Assumptions.assumeTrue(new Mc1201Hierarchy().minecraftAncestors(call.superName).size() > 2, "mc-hierarchy.tsv.gz not on the test classpath");
        assertTrue(PrivateAccess1201.lines(List.of(call), new Mc1201Hierarchy().add(call)).contains(line));
        assertTrue(PrivateAccess1201.lines(List.of(reference), new Mc1201Hierarchy().add(reference)).contains(line));
        assertTrue(PrivateAccess1201.lines(List.of(own), new Mc1201Hierarchy().add(own)).isEmpty(), "the mod's own method is meant");
    }

    private static ClassNode wolf() {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = "mod/MistWolf";
        n.superName = "net/minecraft/world/entity/animal/Wolf";
        n.methods.add(new MethodNode(Opcodes.ACC_PUBLIC, "dye", "()V", null, null));
        return n;
    }

    @Test
    void packagePrivateGameMethodsAreIndexedForOpening() {
        // public in 1.20.1, package-private in 1.21.1: LDLib's model renderer calls it (#322)
        assertTrue(McMembers1201.hidden("net/minecraft/client/resources/model/ModelBakery").methods()
                .contains("getModel(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/resources/model/UnbakedModel;"));
    }

    @Test
    void aPrivateGameMethodCalledThroughAModSubclassIsOpened() {
        ClassNode model = new ClassNode();
        model.version = Opcodes.V17;
        model.name = "mod/CapModel";
        model.superName = "net/minecraft/client/model/HumanoidModel";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "arm", "()V", null, null);
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, model.name, "getAttackArm",
                "(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/entity/HumanoidArm;", false));
        model.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy().add(model);
        org.junit.jupiter.api.Assumptions.assumeTrue(h.minecraftAncestors(model.superName).size() > 1, "mc-hierarchy.tsv.gz not on the test classpath");

        assertTrue(PrivateAccess1201.lines(List.of(model), h).contains("public net.minecraft.client.model.HumanoidModel "
                + "getAttackArm(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/entity/HumanoidArm;"));
    }

    /** The Endergetic Expansion 1.14.4 makes map colours of its own: the constructor is private in 1.21.1. */
    @Test
    void aPrivateGameConstructorTheModCallsIsOpened() {
        ClassNode colours = new ClassNode();
        colours.version = Opcodes.V17;
        colours.name = "mod/Colours";
        colours.superName = "java/lang/Object";
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "net/minecraft/world/level/material/MapColor", "<init>", "(II)V", false));
        colours.methods.add(m);

        assertTrue(PrivateAccess1201.lines(List.of(colours), new Mc1201Hierarchy().add(colours))
                .contains("public net.minecraft.world.level.material.MapColor <init>(II)V"));
    }
}
