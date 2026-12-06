package org.kylepitcock.legacyconnector.loader.transform.compat.ports;

import static org.kylepitcock.legacyconnector.loader.transform.compat.ports.Asm.*;

import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** MOD-SPECIFIC FIXES: MineChem (Minechem 5, 1.7.10). */
final class MinechemFixes {
    private static final String P = "minechem/";
    private static final String HOOKS = "MinechemHooks";

    private MinechemFixes() {}

    static List<PortFix> all() {
        return List.of(
                PortFix.of(P + "tileentity/synthesis/SynthesisRecipe", "Synthesis recipes without ingredients are not registered (book, bookshelf and map were made from energy alone)", (c, a) -> {
                    MethodNode m = a.method("add");
                    AbstractInsnNode[] r = one(m, field(Opcodes.GETSTATIC, "recipes"), op(Opcodes.ALOAD), op(Opcodes.ALOAD), call("put"), op(Opcodes.POP));
                    if (r == null || !a.hasField("shapedRecipe") || !a.hasField("unshapedRecipe")) return false;
                    replace(m, r[3], hook(HOOKS, "putSynthesis", "(Ljava/util/Map;Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"));
                    return true;
                }),
                PortFix.of(P + "tileentity/multiblock/ghostblock/GhostBlock", "Projector ghost blocks drop nothing when mined (they dropped a junk item that deletes itself when placed)", (c, a) -> {
                    if (a.method("quantityDropped", "(Ljava/util/Random;)I") != null) return false;
                    MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "quantityDropped", "(Ljava/util/Random;)I", null, null);
                    m.instructions.add(insn(Opcodes.ICONST_0));
                    m.instructions.add(insn(Opcodes.IRETURN));
                    m.maxStack = 1;
                    m.maxLocals = 2;
                    c.methods.add(m);
                    return true;
                }),
                PortFix.of(P + "tileentity/multiblock/fusion/FusionTileEntity", "Each fusion chamber keeps its own state (it was in static fields shared by every reactor)", (c, a) -> {
                    String[] names = {"canProcess", "fusedResult"};
                    for (String n : names) {
                        FieldNode f = c.fields.stream().filter(x -> x.name.equals(n)).findFirst().orElse(null);
                        if (f == null || (f.access & Opcodes.ACC_STATIC) == 0) return false;
                    }
                    MethodNode clinit = a.method("<clinit>");
                    // every use must be in an instance method (a static one has no reactor to read)
                    for (MethodNode m : c.methods) {
                        if (m == clinit || (m.access & Opcodes.ACC_STATIC) == 0) continue;
                        for (AbstractInsnNode i : code(m)) if (i instanceof FieldInsnNode f && f.owner.equals(c.name) && isOneOf(f.name, names)) return false;
                    }
                    if (clinit != null) {
                        for (String n : names) {
                            // the static initialiser only writes the default value (0 / false), which an instance field has anyway
                            AbstractInsnNode[] r = one(clinit, op(Opcodes.ICONST_0), field(Opcodes.PUTSTATIC, n));
                            if (r == null) return false;
                            remove(clinit, r);
                        }
                    }
                    for (FieldNode f : c.fields) if (isOneOf(f.name, names)) f.access &= ~Opcodes.ACC_STATIC;
                    for (MethodNode m : c.methods) {
                        if (m == clinit) continue;
                        int n = 0;
                        for (AbstractInsnNode i : code(m)) {
                            if (!(i instanceof FieldInsnNode f) || !f.owner.equals(c.name) || !isOneOf(f.name, names)) continue;
                            if (f.getOpcode() == Opcodes.GETSTATIC) {
                                replace(m, f, aload(0), new FieldInsnNode(Opcodes.GETFIELD, f.owner, f.name, f.desc));
                                n++;
                            } else if (f.getOpcode() == Opcodes.PUTSTATIC) {
                                replace(m, f, aload(0), insn(Opcodes.SWAP), new FieldInsnNode(Opcodes.PUTFIELD, f.owner, f.name, f.desc));
                                n++;
                            }
                        }
                        if (n > 0) grow(m, 1, 0);
                    }
                    return true;
                }),
                PortFix.of(P + "tileentity/multiblock/fusion/FusionTileEntity", "A fusion chamber runs when its energy cost is exactly what it stores (power off: needs 0, has 0)", (c, a) -> {
                    MethodNode m = a.method("updateEntity", "()V");
                    AbstractInsnNode[] r = one(m, call("getEnergyNeeded"), op(Opcodes.ALOAD), call("getEnergyStored"), op(Opcodes.IF_ICMPGE));
                    if (r == null) return false;
                    replace(m, r[3], new JumpInsnNode(Opcodes.IF_ICMPGT, ((JumpInsnNode) r[3]).label));
                    return true;
                }),
                PortFix.of(P + "tileentity/multiblock/fission/FissionTileEntity", "A fission chamber's output stops at 62 (a stack of 63 took two more: 65)", (c, a) -> {
                    AbstractInsnNode[] hit = null;
                    MethodNode in = null;
                    for (MethodNode m : c.methods) {
                        for (AbstractInsnNode[] r : find(m, field(Opcodes.GETFIELD, "stackSize"), intConst(64), op(Opcodes.IF_ICMPGE))) {
                            if (hit != null) return false;
                            hit = r;
                            in = m;
                        }
                    }
                    if (hit == null) return false;
                    replace(in, hit[1], new IntInsnNode(Opcodes.BIPUSH, 63));
                    return true;
                }),
                PortFix.of(P + "tileentity/prefab/TileEntityProxy", "Fusion and fission proxies find their reactor after a reload (the absolute position was saved and read back as an offset)", (c, a) -> {
                    MethodNode m = a.method("readFromNBT");
                    String te = a.mc("net/minecraft/tileentity/TileEntity");
                    String[][] axes = {{"managerXOffset", "xCoord"}, {"managerYOffset", "yCoord"}, {"managerZOffset", "zCoord"}};
                    AbstractInsnNode[][] hits = new AbstractInsnNode[3][];
                    for (int k = 0; k < 3; k++) {
                        hits[k] = one(m, ldc(axes[k][0]), call("getInteger"), field(Opcodes.PUTFIELD, axes[k][0]));
                        if (hits[k] == null) return false;
                    }
                    MethodNode write = a.method("writeToNBT");
                    if (one(write, field(Opcodes.GETFIELD, "manager"), field(Opcodes.GETFIELD, "xCoord")) == null) return false; // writes the absolute position
                    for (int k = 0; k < 3; k++) {
                        after(m, hits[k][1], aload(0), new FieldInsnNode(Opcodes.GETFIELD, te, axes[k][1], "I"), insn(Opcodes.ISUB));
                    }
                    grow(m, 1, 0);
                    return true;
                }),
                PortFix.of(P + "tileentity/synthesis/SynthesisTileEntityRenderer", "The synthesis arm moves while the machine can afford its recipe (the check was inverted)", (c, a) -> {
                    for (MethodNode m : c.methods) {
                        AbstractInsnNode[] r = one(m, call("canAffordRecipe"), op(Opcodes.IFNE));
                        if (r == null) continue;
                        replace(m, r[1], new JumpInsnNode(Opcodes.IFEQ, ((JumpInsnNode) r[1]).label));
                        return true;
                    }
                    return false;
                }),
                PortFix.of(P + "item/polytool/PolytoolContainer", "The polytool's infusion slot gives its item back when the screen closes (it was deleted)", (c, a) -> {
                    String player = a.mcDesc("net/minecraft/entity/player/EntityPlayer");
                    if (a.method("onContainerClosed") != null || !c.superName.endsWith("/inventory/Container")) return false;
                    MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "onContainerClosed", "(" + player + ")V", null, null);
                    m.instructions.add(aload(0));
                    m.instructions.add(aload(1));
                    m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, c.superName, "onContainerClosed", "(" + player + ")V", false));
                    m.instructions.add(aload(0));
                    m.instructions.add(aload(1));
                    m.instructions.add(hook(HOOKS, "polytoolClosed", "(Ljava/lang/Object;" + player + ")V"));
                    m.instructions.add(insn(Opcodes.RETURN));
                    m.maxStack = 2;
                    m.maxLocals = 2;
                    c.methods.add(m);
                    return true;
                }),
                PortFix.of(P + "tileentity/decomposer/DecomposerBlock", "A broken decomposer drops its output buffer too (it was lost)", (c, a) -> {
                    MethodNode m = a.method("addStacksDroppedOnBlockBreak");
                    if (m == null || !m.desc.endsWith("Ljava/util/ArrayList;)V")) return false;
                    head(m, aload(1), aload(2), hook(HOOKS, "decomposerBuffer", "(Ljava/lang/Object;Ljava/util/ArrayList;)V"));
                    grow(m, 2, 0);
                    return true;
                }),
                PortFix.of(P + "MinechemItemsRegistration", "Dungeon chests hold one blueprint at a time (a stack of 10 to 80)", (c, a) -> {
                    int n = 0;
                    for (MethodNode m : c.methods) {
                        for (AbstractInsnNode[] r : find(m, intConst(10), intConst(80), op(Opcodes.ICONST_1), i -> i instanceof MethodInsnNode mi
                                && mi.name.equals("<init>") && mi.owner.endsWith("/WeightedRandomChestContent"))) {
                            replace(m, r[0], insn(Opcodes.ICONST_1));
                            replace(m, r[1], insn(Opcodes.ICONST_1));
                            n++;
                        }
                    }
                    return n > 0;
                }),
                PortFix.of(P + "item/chemistjournal/ChemistJournalGui", "The journal search ignores case (typed capitals never matched)", (c, a) -> {
                    for (MethodNode m : c.methods) {
                        AbstractInsnNode[] r = one(m, call("getText"), call("contains"));
                        if (r == null) continue;
                        after(m, r[0], new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/lang/String", "toLowerCase", "()Ljava/lang/String;", false));
                        return true;
                    }
                    return false;
                }));
    }

    private static boolean isOneOf(String s, String... names) {
        for (String n : names) if (n.equals(s)) return true;
        return false;
    }
}
