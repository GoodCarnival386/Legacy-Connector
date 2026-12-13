package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** {@link ClientOnlyMethodGuard}: a void method that reaches the client on every path returns at once on a dedicated server. */
class ClientOnlyMethodGuardTest implements Opcodes {
    private static final String SHIM = "legacyconnector/v1_12_2/";

    private static ClassNode node() {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = "mod/Registrar";
        n.superName = "java/lang/Object";
        return n;
    }

    /** {@code static void register() { new <type>(); registry(); }} */
    private static void method(ClassNode n, String type) {
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "register", "()V", null, null);
        m.visitTypeInsn(NEW, type);
        m.visitInsn(DUP);
        m.visitMethodInsn(INVOKESPECIAL, type, "<init>", "()V", false);
        m.visitInsn(POP);
        m.visitMethodInsn(INVOKESTATIC, "mod/Registry", "registerAll", "()V", false);
        m.visitInsn(RETURN);
        m.visitMaxs(2, 0);
        n.methods.add(m);
    }

    @Test
    void aMethodThatAlwaysBuildsAClientObjectIsGuarded() {
        ClassNode n = node();
        method(n, SHIM + "net/minecraft/client/renderer/texture/TextureAtlasSprite");
        assertEquals(1, ClientOnlyMethodGuard.apply(n, SHIM));
    }

    @Test
    void aClientPackageClassTheDedicatedServerHadIsNoClientUse() {
        // a registry entry carrying its model location is built on both sides: the registration must still run on a server
        ClassNode n = node();
        method(n, SHIM + "net/minecraft/client/renderer/block/model/ModelResourceLocation");
        assertEquals(0, ClientOnlyMethodGuard.apply(n, SHIM));
    }

    @Test
    void anIconRegistrarThatOnlyAsksTheRegisterForIconsRunsOnAServer() {
        // void registerBlockIcons(IIconRegister r) { this.icon = r.registerIcon("mod:ore"); }
        ClassNode n = node();
        String register = "legacyconnector/v1_7_10/net/minecraft/client/renderer/texture/IIconRegister";
        String icon = "Llegacyconnector/v1_7_10/net/minecraft/util/IIcon;";
        MethodNode m = new MethodNode(ACC_PUBLIC, "registerBlockIcons", "(L" + register + ";)V", null, null);
        m.visitVarInsn(ALOAD, 0);
        m.visitVarInsn(ALOAD, 1);
        m.visitLdcInsn("mod:ore");
        m.visitMethodInsn(INVOKEINTERFACE, register, "registerIcon", "(Ljava/lang/String;)" + icon, true);
        m.visitFieldInsn(PUTFIELD, n.name, "icon", icon);
        m.visitInsn(RETURN);
        m.visitMaxs(3, 2);
        n.methods.add(m);
        assertEquals(0, ClientOnlyMethodGuard.apply(n, "legacyconnector/v1_7_10/"));
    }
}
