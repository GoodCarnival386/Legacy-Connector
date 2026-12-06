package org.kylepitcock.legacyconnector.loader.transform.compat.ports;

import static org.kylepitcock.legacyconnector.loader.transform.compat.ports.Asm.*;

import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** MOD-SPECIFIC FIXES: Natura 2.2.x (1.7.10). */
final class NaturaFixes {
    private static final String P = "mods/natura/";
    private static final String HOOKS = "NaturaHooks";

    private NaturaFixes() {}

    static List<PortFix> all() {
        return List.of(
                PortFix.of(P + "items/BoneBag", "The bone bag uses one bag per use (it took another for every grass block it fertilised)", (c, a) -> {
                    MethodNode m = a.method("applyBonemeal");
                    AbstractInsnNode[] r = one(m, op(Opcodes.ALOAD), op(Opcodes.DUP), field(Opcodes.GETFIELD, "stackSize"), op(Opcodes.ICONST_1),
                            op(Opcodes.ISUB), field(Opcodes.PUTFIELD, "stackSize"));
                    if (r == null) return false;
                    remove(m, r);
                    return true;
                }),
                PortFix.of(P + "entity/NitroCreeper", "Nitro creepers save their fuse under their own key (a reloaded one got the vanilla creeper's fuse)", (c, a) -> {
                    int n = 0;
                    for (String name : new String[] {"writeEntityToNBT", "readEntityFromNBT"}) {
                        MethodNode m = a.method(name);
                        if (m == null) continue;
                        for (AbstractInsnNode[] r : find(m, ldc("Fuse"))) {
                            ((LdcInsnNode) r[0]).cst = "NitroFuse";
                            n++;
                        }
                    }
                    return n >= 2;
                }),
                PortFix.of(P + "blocks/GrassBlock", "Topiary, blue and autumn grass drop their own kind (every kind dropped the first)", (c, a) -> {
                    if (a.method("damageDropped", "(I)I") != null) return false;
                    MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "damageDropped", "(I)I", null, null);
                    m.instructions.add(iload(1));
                    m.instructions.add(insn(Opcodes.IRETURN));
                    m.maxStack = 1;
                    m.maxLocals = 2;
                    c.methods.add(m);
                    return true;
                }),
                PortFix.of(P + "blocks/tech/RespawnObelisk", "The obelisk's message has its space back (\"PlayerSpawn point set!\")", (c, a) -> {
                    int n = 0;
                    for (MethodNode m : c.methods) {
                        for (AbstractInsnNode[] r : find(m, ldc("Spawn point set!"))) {
                            ((LdcInsnNode) r[0]).cst = " Spawn point set!";
                            n++;
                        }
                    }
                    return n > 0;
                }),
                PortFix.of(P + "entity/HeatscarSpider", "Heatscar spiders release their babies only when they die (also when they despawned)", (c, a) -> {
                    MethodNode m = a.method("setDead", "()V");
                    AbstractInsnNode[] r = one(m, field(Opcodes.GETFIELD, "worldObj"), field(Opcodes.GETFIELD, "isRemote"));
                    if (r == null) return false;
                    replace(m, r[1], aload(0), hook(HOOKS, "skipDeathSpawn", "(" + a.mcDesc("net/minecraft/world/World") + "Ljava/lang/Object;)Z"));
                    grow(m, 1, 0);
                    return true;
                }),
                PortFix.of(P + "items/tools/NaturaKama", "The kama cuts every leaves block fast (only the first vanilla leaves block counted)", (c, a) -> {
                    MethodNode m = a.method("getStrVsBlock");
                    AbstractInsnNode[] r = one(m, op(Opcodes.ALOAD), field(Opcodes.GETSTATIC, "leaves"), op(Opcodes.IF_ACMPEQ));
                    if (r == null) return false;
                    replace(m, r[1], hook(HOOKS, "isLeaves", "(Ljava/lang/Object;)Z"));
                    replace(m, r[2], new JumpInsnNode(Opcodes.IFNE, ((JumpInsnNode) r[2]).label));
                    return true;
                }),
                PortFix.of(P + "entity/ImpEntity", "Imps breed with glowshroom stews only (the fusewood-bowl mushroom stew also counted)", (c, a) -> {
                    MethodNode m = a.method("isBreedingItem");
                    AbstractInsnNode[] r = one(m, call("getItemDamage"), intConst(13), op(Opcodes.IF_ICMPLT));
                    if (r == null) return false;
                    replace(m, r[1], new IntInsnNode(Opcodes.BIPUSH, 14)); // stews are bowl + 14 * kind: 14.. are glowshroom
                    return true;
                }),
                PortFix.of(P + "common/PHNatura", "The 'drop barley/cotton seeds from grass' options each drive their own seed (the labels were swapped)", (c, a) -> {
                    LdcInsnNode cotton = null, barley = null;
                    for (MethodNode m : c.methods) {
                        for (AbstractInsnNode[] r : find(m, ldc("Drop cotton seeds from grass"))) cotton = (LdcInsnNode) r[0];
                        for (AbstractInsnNode[] r : find(m, ldc("Drop barley seeds from grass"))) barley = (LdcInsnNode) r[0];
                    }
                    if (cotton == null || barley == null) return false;
                    // only when each label is followed by the other seed's field, as in 2.2.0.1
                    if (!storesTo(cotton, "dropBarley") || !storesTo(barley, "dropCotton")) return false;
                    cotton.cst = "Drop barley seeds from grass";
                    barley.cst = "Drop cotton seeds from grass";
                    return true;
                }),
                PortFix.of(P + "worldgen/BaseCloudWorldgen", "Medium dark clouds are dark (a typo generated a white cloud)", (c, a) -> {
                    MethodNode m = a.method("generate");
                    if (m == null || !a.hasField("mediumdarkcloud")) return false;
                    AbstractInsnNode[] r = one(m, field(Opcodes.GETFIELD, "smalldarkcloud"));
                    if (r == null) return false;
                    for (AbstractInsnNode i = r[0]; i != null; i = i.getNext()) {
                        if (!(i instanceof FieldInsnNode f) || f.getOpcode() != Opcodes.GETFIELD) continue;
                        if (f.name.equals("largedarkcloud")) return false;
                        if (f.name.equals("mediumcloud")) {
                            f.name = "mediumdarkcloud";
                            return true;
                        }
                    }
                    return false;
                }),
                PortFix.of(P + "common/NContent", "Mushroom stew in Natura bowls takes a red mushroom (it asked for a red mushroom block)", (c, a) -> {
                    FieldInsnNode block = null, mushroom = null;
                    MethodNode in = null;
                    for (MethodNode m : c.methods) {
                        for (AbstractInsnNode[] r : find(m, field(Opcodes.GETSTATIC, "red_mushroom_block"))) {
                            if (block != null) return false;
                            block = (FieldInsnNode) r[0];
                            in = m;
                        }
                        for (AbstractInsnNode[] r : find(m, field(Opcodes.GETSTATIC, "red_mushroom"))) mushroom = (FieldInsnNode) r[0];
                    }
                    if (block == null || mushroom == null || !block.owner.equals(mushroom.owner)) return false;
                    // the stew recipe: brown mushroom, then the red one, in the same shapeless recipe
                    AbstractInsnNode[] r = one(in, field(Opcodes.GETSTATIC, "brown_mushroom"), any(), any(), any(), any(), any(), any(),
                            field(Opcodes.GETSTATIC, "red_mushroom_block"));
                    if (r == null) return false;
                    replace(in, r[7], new FieldInsnNode(Opcodes.GETSTATIC, mushroom.owner, mushroom.name, mushroom.desc));
                    return true;
                }));
    }

    /** Whether the configuration value read after {@code label} goes to static field {@code name}. */
    private static boolean storesTo(AbstractInsnNode label, String name) {
        for (AbstractInsnNode i = label.getNext(); i != null; i = i.getNext()) {
            if (i instanceof LdcInsnNode) return false;
            if (i instanceof FieldInsnNode f && f.getOpcode() == Opcodes.PUTSTATIC) return f.name.equals(name);
        }
        return false;
    }
}
