package org.kylepitcock.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Forward stages B and C: until 1.19.2 a sprite owned its image, and a Forge sprite loader built the sprite itself, often a class of the mod extending
 * {@code TextureAtlasSprite} through the constructor {@code (TextureAtlas, TextureAtlasSprite.Info, int mipLevel, int atlasWidth, int atlasHeight, int x,
 * int y, NativeImage)} and overriding {@code upload(int, int, NativeImage[])} to make the image (XyCraft's procedural cloud texture). 1.19.3 moved the image
 * into {@code SpriteContents} and dropped both. A direct subclass calling that constructor extends the layer's {@code LegacyAtlasSprite1192} instead, which
 * keeps the constructor and the upload hook; its super calls go there. Runs after the class renames ({@code TextureAtlasSprite$Info} is the layer's
 * {@code LegacySpriteInfo1192} by then; the 1.19.2 name is accepted as well).
 */
final class OldSprite1192Pass {
    static final String SPRITE = "net/minecraft/client/renderer/texture/TextureAtlasSprite";
    static final String BASE = "org/kylepitcock/legacyconnector/v1_19_2/migrate/LegacyAtlasSprite1192";
    private static final String TAIL = "IIIIILcom/mojang/blaze3d/platform/NativeImage;)V";
    private static final String HEAD = "(Lnet/minecraft/client/renderer/texture/TextureAtlas;L";
    static final String OLD_CTOR = HEAD + "net/minecraft/client/renderer/texture/TextureAtlasSprite$Info;" + TAIL;
    static final String CTOR = HEAD + "org/kylepitcock/legacyconnector/v1_19_2/migrate/LegacySpriteInfo1192;" + TAIL;

    private OldSprite1192Pass() {}

    /** Returns the number of super calls moved to the layer's base (0 when the class is not such a sprite). */
    static int apply(ClassNode node) {
        if (!SPRITE.equals(node.superName) || !callsOldConstructor(node)) return 0;
        node.superName = BASE;
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode in : m.instructions) {
                if (!(in instanceof MethodInsnNode c) || c.getOpcode() != Opcodes.INVOKESPECIAL || !c.owner.equals(SPRITE)) continue;
                c.owner = BASE;
                if (c.name.equals("<init>")) c.desc = CTOR;
                n++;
            }
        }
        return n;
    }

    private static boolean callsOldConstructor(ClassNode node) {
        for (MethodNode m : node.methods) {
            if (!m.name.equals("<init>") || m.instructions == null) continue;
            for (AbstractInsnNode in : m.instructions) {
                if (in instanceof MethodInsnNode c && c.getOpcode() == Opcodes.INVOKESPECIAL && c.owner.equals(SPRITE) && c.name.equals("<init>")
                        && (c.desc.equals(CTOR) || c.desc.equals(OLD_CTOR))) return true;
            }
        }
        return false;
    }
}
