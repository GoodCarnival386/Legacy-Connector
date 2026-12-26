package org.kylebeep.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.Frame;
import org.objectweb.asm.tree.analysis.SourceInterpreter;
import org.objectweb.asm.tree.analysis.SourceValue;

/**
 * A flying mob that looks for a place to go draws random places around itself until one lies above the old world's ground:
 * {@code do { y = entity.posY + (rand - 0.5) * 40; } while (!(y > 10.0))}. In a modern overworld (-64 to 319), and on a superflat one always
 * (surface at -60), no draw can pass, the loop never ends and the server thread hangs: everything stops except the player's own client (#742).
 *
 * <p>Rule. In a loop that both draws and tests the height, a comparison of a double local, or of a double field of {@code this}, with a constant
 * from 0 to 16 counts from the world's real bottom ({@code BuildHeight.shiftBottom(entity, constant)}, the constant itself where the world keeps
 * the old range). Every store of that local or field in the method has to be an entity's {@code posY} plus or minus something that reads no
 * other height, so a difference of two heights keeps its meaning. A comparison outside a loop is left as it is: it ends either way.</p>
 */
public final class PlaceSearchFloor {
    private static final double HIGHEST_FLOOR = 16.0D;
    private static final String GETTER = "mcc$get$";

    private PlaceSearchFloor() {}

    /** Number of comparisons rewritten in the class. */
    public static int apply(ClassNode node, Hierarchy hierarchy, LegacyVersion version) {
        String helper, desc;
        String entity = version.linkPrefix() + "net/minecraft/entity/Entity";
        if (version.family() == LegacyVersion.V1_7_10) {
            helper = "org/kylebeep/legacyconnector/v1_7_10/bridge/BuildHeight";
            desc = "(L" + entity + ";D)D";
        } else if (version.family() == LegacyVersion.V1_12_2) {
            helper = "org/kylebeep/legacyconnector/v1_12_2/bridge/BuildHeight1122";
            desc = "(Ljava/lang/Object;D)D";
        } else return 0;
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null || m.instructions.size() == 0 || !hasCandidate(m)) continue;
            try {
                n += new Search(m, new Analyzer<>(new SourceInterpreter()).analyze(node.name, m), node.name, entity, hierarchy).rewrite(helper, desc);
            } catch (AnalyzerException | RuntimeException e) {
                continue; // leave a method the analyzer cannot follow as it is
            }
        }
        return n;
    }

    private static boolean hasCandidate(MethodNode m) {
        boolean height = false, compare = false;
        for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
            height |= isPosY(in);
            compare |= isFloorTest(in);
        }
        return height && compare;
    }

    /** A constant from 0 to 16, a double comparison and its branch. */
    private static boolean isFloorTest(AbstractInsnNode in) {
        double d = constant(in);
        if (!(d >= 0.0D && d <= HIGHEST_FLOOR) || in.getNext() == null) return false;
        int cmp = in.getNext().getOpcode();
        if (cmp != Opcodes.DCMPL && cmp != Opcodes.DCMPG || in.getNext().getNext() == null) return false;
        int jump = in.getNext().getNext().getOpcode();
        return jump >= Opcodes.IFLT && jump <= Opcodes.IFLE;
    }

    private static double constant(AbstractInsnNode in) {
        if (in.getOpcode() == Opcodes.DCONST_0) return 0.0D;
        if (in.getOpcode() == Opcodes.DCONST_1) return 1.0D;
        return in instanceof LdcInsnNode ldc && ldc.cst instanceof Double d ? d : Double.NaN;
    }

    /** The name of the field an instruction reads: itself, or (1.7.10, where the linker made it a virtual field before this pass) through its {@code mcc$get$} accessor. */
    private static String readField(AbstractInsnNode in) {
        if (in instanceof FieldInsnNode f) return f.name;
        return in instanceof MethodInsnNode c && c.getOpcode() == Opcodes.INVOKESTATIC && c.name.startsWith(GETTER) ? c.name.substring(GETTER.length()) : "";
    }

    private static boolean isPosY(AbstractInsnNode in) {
        String name = readField(in);
        if (!name.equals("posY") && !name.equals("field_70163_u")) return false;
        return in instanceof FieldInsnNode f ? f.getOpcode() == Opcodes.GETFIELD && f.desc.equals("D")
                : in instanceof MethodInsnNode c && c.desc.endsWith(";)D") && Type.getArgumentCount(c.desc) == 1;
    }

    /** The class whose height {@link #isPosY} reads. */
    private static String ownerOfPosY(AbstractInsnNode in) {
        return in instanceof MethodInsnNode c ? Type.getArgumentTypes(c.desc)[0].getInternalName() : ((FieldInsnNode) in).owner;
    }

    private static boolean readsHeight(AbstractInsnNode in) {
        String name = readField(in);
        return isPosY(in) || name.endsWith("PosY") || name.equals("minY") || name.equals("maxY") || name.equals("yCoord");
    }

    private static final class Search {
        final MethodNode m;
        final Frame<SourceValue>[] frames;
        final String self, entity;
        final Hierarchy hierarchy;
        final Map<String, Boolean> entities = new HashMap<>();

        Search(MethodNode m, Frame<SourceValue>[] frames, String self, String entity, Hierarchy hierarchy) {
            this.m = m;
            this.frames = frames;
            this.self = self;
            this.entity = entity;
            this.hierarchy = hierarchy;
        }

        int rewrite(String helper, String desc) {
            List<Runnable> edits = new ArrayList<>();
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                if (!isFloorTest(in) || frames[index(in)] == null) continue;
                List<AbstractInsnNode> who = drawnFrom(top(in, 0), index(in));
                if (who == null) continue;
                AbstractInsnNode constant = in;
                InsnList call = new InsnList();
                for (AbstractInsnNode w : who) call.add(w.clone(null));
                call.add(new LdcInsnNode(constant(constant)));
                call.add(new MethodInsnNode(Opcodes.INVOKESTATIC, helper, "shiftBottom", desc, false));
                edits.add(() -> {
                    m.instructions.insert(constant, call);
                    m.instructions.remove(constant);
                });
            }
            edits.forEach(Runnable::run);
            if (!edits.isEmpty()) m.maxStack += 1;
            return edits.size();
        }

        /** The instructions that load the entity whose height the tested value was drawn around, in the same loop; null when it is no such value. */
        private List<AbstractInsnNode> drawnFrom(SourceValue tested, int at) {
            AbstractInsnNode load = single(tested);
            List<AbstractInsnNode> stores = new ArrayList<>();
            if (load instanceof VarInsnNode v && v.getOpcode() == Opcodes.DLOAD) {
                stores.addAll(frames[index(load)].getLocal(v.var).insns);
            } else if (load instanceof FieldInsnNode f && f.getOpcode() == Opcodes.GETFIELD && f.owner.equals(self) && isThis(top(load, 0))) {
                for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                    if (in instanceof FieldInsnNode p && p.getOpcode() == Opcodes.PUTFIELD && p.owner.equals(f.owner) && p.name.equals(f.name) && p.desc.equals(f.desc)) {
                        if (frames[index(in)] == null || !isThis(top(in, 1))) return null;
                        stores.add(in);
                    }
                }
            }
            if (stores.isEmpty()) return null;
            List<AbstractInsnNode> who = null;
            for (AbstractInsnNode store : stores) {
                if (store.getOpcode() != Opcodes.DSTORE && store.getOpcode() != Opcodes.PUTFIELD || !sameLoop(index(store), at)) return null;
                who = place(top(store, 0));
                if (who == null) return null;
            }
            return who;
        }

        /** {@code entity.posY}, plus or minus values that read no height: how to load that entity again. */
        private List<AbstractInsnNode> place(SourceValue v) {
            AbstractInsnNode in = single(v);
            if (in == null) return null;
            if (isPosY(in)) return isEntity(ownerOfPosY(in), 0) ? receiver(top(in, 0)) : null;
            if (in.getOpcode() == Opcodes.DADD) {
                List<AbstractInsnNode> left = place(top(in, 1));
                if (left != null) return isOffset(top(in, 0), 0) ? left : null;
                return isOffset(top(in, 1), 0) ? place(top(in, 0)) : null;
            }
            return in.getOpcode() == Opcodes.DSUB && isOffset(top(in, 0), 0) ? place(top(in, 1)) : null;
        }

        /** No height goes into the value, as far as its arithmetic shows. */
        private boolean isOffset(SourceValue v, int depth) {
            if (depth > 24 || v.insns.isEmpty()) return false;
            for (AbstractInsnNode in : v.insns) {
                if (readsHeight(in)) return false;
                int op = in.getOpcode(), operands = op >= Opcodes.IADD && op <= Opcodes.DREM ? 2 : op >= Opcodes.INEG && op <= Opcodes.DNEG || op >= Opcodes.I2L && op <= Opcodes.I2S ? 1 : 0;
                for (int i = 0; i < operands; i++) if (!isOffset(top(in, i), depth + 1)) return false;
                if (op >= Opcodes.ILOAD && op <= Opcodes.DLOAD) {
                    for (AbstractInsnNode store : frames[index(in)].getLocal(((VarInsnNode) in).var).insns) {
                        if (store.getOpcode() >= Opcodes.ISTORE && store.getOpcode() <= Opcodes.DSTORE && !isOffset(top(store, 0), depth + 1)) return false;
                    }
                }
            }
            return true;
        }

        /** {@code this}, or fields read from it one after the other: safe to load a second time. */
        private List<AbstractInsnNode> receiver(SourceValue v) {
            AbstractInsnNode in = single(v);
            if (isThis(v)) return new ArrayList<>(List.of(in));
            if (in == null || in.getOpcode() != Opcodes.GETFIELD) return null;
            List<AbstractInsnNode> load = receiver(top(in, 0));
            if (load != null) load.add(in);
            return load;
        }

        private boolean isThis(SourceValue v) {
            return (m.access & Opcodes.ACC_STATIC) == 0 && single(v) instanceof VarInsnNode a && a.getOpcode() == Opcodes.ALOAD && a.var == 0;
        }

        /** A jump behind both instructions leads to a place in front of both. */
        private boolean sameLoop(int a, int b) {
            for (int i = Math.max(a, b); i < m.instructions.size(); i++) {
                if (m.instructions.get(i) instanceof JumpInsnNode j && index(j.label) <= Math.min(a, b)) return true;
            }
            return false;
        }

        private boolean isEntity(String name, int depth) {
            if (name == null || depth > 32) return false;
            if (name.equals(entity)) return true;
            if (name.startsWith("java/")) return false;
            Boolean known = entities.get(name);
            if (known != null) return known;
            ClassInfo info = hierarchy.find(name);
            boolean is = info != null && isEntity(info.superName, depth + 1);
            entities.put(name, is);
            return is;
        }

        /** The value {@code below} places under the top of the stack when the instruction runs. */
        private SourceValue top(AbstractInsnNode in, int below) {
            Frame<SourceValue> f = frames[index(in)];
            return f.getStack(f.getStackSize() - 1 - below);
        }

        private static AbstractInsnNode single(SourceValue v) {
            return v.insns.size() == 1 ? v.insns.iterator().next() : null;
        }

        private int index(AbstractInsnNode in) {
            return m.instructions.indexOf(in);
        }
    }
}
