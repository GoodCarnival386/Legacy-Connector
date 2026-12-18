package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

class OldSprite1192PassTest implements Opcodes {
    private static ClassNode sprite(String ctor) {
        ClassNode n = new ClassNode();
        n.name = "mod/CloudSprite";
        n.superName = OldSprite1192Pass.SPRITE;
        MethodNode init = new MethodNode(ACC_PROTECTED, "<init>", "()V", null, null);
        init.instructions.add(new MethodInsnNode(INVOKESPECIAL, OldSprite1192Pass.SPRITE, "<init>", ctor, false));
        init.instructions.add(new InsnNode(RETURN));
        MethodNode upload = new MethodNode(ACC_PROTECTED, "upload", "(II[Lcom/mojang/blaze3d/platform/NativeImage;)V", null, null);
        upload.instructions.add(new MethodInsnNode(INVOKESPECIAL, OldSprite1192Pass.SPRITE, "upload", "(II[Lcom/mojang/blaze3d/platform/NativeImage;)V", false));
        upload.instructions.add(new InsnNode(RETURN));
        n.methods.add(init);
        n.methods.add(upload);
        return n;
    }

    @Test
    void aSpriteBuiltWith1192sConstructorExtendsTheLayersBase() {
        for (String ctor : new String[] {OldSprite1192Pass.OLD_CTOR, OldSprite1192Pass.CTOR}) {
            ClassNode n = sprite(ctor);
            assertEquals(2, OldSprite1192Pass.apply(n));
            assertEquals(OldSprite1192Pass.BASE, n.superName);
            MethodInsnNode init = (MethodInsnNode) n.methods.get(0).instructions.getFirst();
            assertEquals(OldSprite1192Pass.BASE, init.owner);
            assertEquals(OldSprite1192Pass.CTOR, init.desc);
            assertEquals(OldSprite1192Pass.BASE, ((MethodInsnNode) n.methods.get(1).instructions.getFirst()).owner, "super.upload goes to the base");
        }
    }

    @Test
    void aSpriteOfTheNewShapeIsLeft() {
        ClassNode n = sprite("(Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/client/renderer/texture/SpriteContents;IIII)V");
        assertEquals(0, OldSprite1192Pass.apply(n));
        assertEquals(OldSprite1192Pass.SPRITE, n.superName);
    }
}
