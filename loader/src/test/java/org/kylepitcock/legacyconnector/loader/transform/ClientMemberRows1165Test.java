package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Vanilla members a 1.16.5 library wraps for its users and 1.21.1 renamed or re-typed: the mouse's turn of the player (to 1.20.4), the selected language
 * (a LanguageInfo to 1.19.3), a map colour's shade by number (to 1.17) and two item constants (to 1.17). Each had no row, so the call was unresolved.
 */
class ClientMemberRows1165Test implements Opcodes {
    private static final String MOUSE = "net/minecraft/client/MouseHandler";
    private static final String LANGUAGES = "net/minecraft/client/resources/language/LanguageManager";
    private static final String INFO = "net/minecraft/client/resources/language/LanguageInfo";
    private static final String COLOR = "net/minecraft/world/level/material/MapColor";
    private static final String ITEMS = "net/minecraft/world/item/Items";

    /** The calls left of one virtual call with its receiver and arguments, after the tables of the source version. */
    private static List<String> migrated(String source, String owner, String name, String desc) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = "test/Util";
        n.superName = "java/lang/Object";
        Type ret = Type.getReturnType(desc);
        Type[] args = Type.getArgumentTypes(desc);
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "call", "(L" + owner + ";" + desc.substring(1), null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        int slot = 1;
        for (Type a : args) {
            m.instructions.add(new VarInsnNode(a.getOpcode(ILOAD), slot));
            slot += a.getSize();
        }
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, owner, name, desc, false));
        m.instructions.add(new InsnNode(ret.getOpcode(IRETURN)));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource(source));
        List<String> calls = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode c) calls.add(c.owner + "." + c.name + c.desc);
        return calls;
    }

    /** The settings packet had getters up to 1.17.1 and the components of a record up to 1.20.1; 1.21.1's holds one ClientInformation. */
    @Test
    void theSettingsPacketIsReadThroughItsClientInformation() {
        // the transformer names the member first (under the packet's old class name), then the calls of the packet by its new name are migrated
        String old = "net/minecraft/network/protocol/game/ServerboundClientInformationPacket";
        String packet = "net/minecraft/network/protocol/common/ServerboundClientInformationPacket";
        String now = "org/kylepitcock/legacyconnector/v1_20_1/migrate/ClientInformation1201.";
        for (String[] r : new String[][] {{"getViewDistance", "viewDistance", "I"}, {"getChatColors", "chatColors", "Z"}, {"getModelCustomisation", "modelCustomisation", "I"},
                {"isTextFilteringEnabled", "textFilteringEnabled", "Z"}, {"getMainHand", "mainHand", "Lnet/minecraft/world/entity/HumanoidArm;"}}) {
            String desc = "()" + r[2];
            for (String source : List.of("1.16.5", "1.17.1")) assertEquals(r[1], Mc1201Tables.forSource(source).renamedMember(old, r[0], desc), source + " " + r[0]);
            for (String source : List.of("1.16.5", "1.17.1", "1.18.2", "1.20.1")) {
                assertEquals(r[1], Mc1201Tables.forSource(source).renamedMember(old, r[1], desc), source + " " + r[1]);
                assertEquals(List.of(now + r[1] + "(L" + packet + ";)" + r[2]), migrated(source, packet, r[1], desc), source + " " + r[1]);
            }
        }
    }

    @Test
    void theMouseTurnsThePlayerThroughTheMethodThatReadsTheClock() {
        for (String source : List.of("1.16.5", "1.20.1")) {
            assertEquals(List.of(MOUSE + ".handleAccumulatedMovement()V"), migrated(source, MOUSE, "turnPlayer", "()V"), source);
        }
        // a mixin into turnPlayer means its body, which 1.21.1 has in turnPlayer(double): no rename
        assertNull(Mc1201Tables.forSource("1.20.1").members.get(MOUSE + ".turnPlayer()V"));
    }

    @Test
    void theSelectedLanguageIsSetFromItsInfo() {
        for (String source : List.of("1.16.5", "1.19.2")) {
            assertEquals(List.of("org/kylepitcock/legacyconnector/v1_19_2/migrate/ClientMisc1192.setSelected(L" + LANGUAGES + ";L" + INFO + ";)V"),
                    migrated(source, LANGUAGES, "setSelected", "(L" + INFO + ";)V"), source);
        }
        // 1.20.1's own call takes the code already
        assertEquals(List.of(LANGUAGES + ".setSelected(Ljava/lang/String;)V"), migrated("1.20.1", LANGUAGES, "setSelected", "(Ljava/lang/String;)V"));
    }

    @Test
    void aMapColorShadeByNumberIsAskedByItsBrightness() {
        for (String source : List.of("1.16.5", "1.17.1")) {
            assertEquals(List.of("org/kylepitcock/legacyconnector/v1_17_1/migrate/Misc1171.calculateRgbColor(L" + COLOR + ";I)I"),
                    migrated(source, COLOR, "calculateRGBColor", "(I)I"), source);
        }
    }

    @Test
    void itemConstantsRenamedIn118() {
        for (String source : List.of("1.16.5", "1.17.1")) {
            assertEquals("GLOBE_BANNER_PATTERN", Mc1201Tables.forSource(source).members.get(ITEMS + ".GLOBE_BANNER_PATTER:*"), source);
        }
        assertEquals("FLOWERING_AZALEA_LEAVES", Mc1201Tables.forSource("1.17.1").members.get(ITEMS + ".AZALEA_LEAVES_FLOWERS:*"));
    }
}
