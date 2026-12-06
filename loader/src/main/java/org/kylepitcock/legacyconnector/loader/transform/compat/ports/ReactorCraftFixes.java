package org.kylepitcock.legacyconnector.loader.transform.compat.ports;

import static org.kylepitcock.legacyconnector.loader.transform.compat.ports.Asm.*;

import java.util.ArrayList;
import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/** MOD-SPECIFIC FIXES: ReactorCraft (Reika, 1.7.10). */
final class ReactorCraftFixes {
    private static final String P = "Reika/ReactorCraft/";
    private static final String HOOKS = "ReactorCraftHooks";

    private ReactorCraftFixes() {}

    static List<PortFix> all() {
        List<PortFix> all = new ArrayList<>();
        all.add(PortFix.of(P + "Blocks/BlockReactorTile", "The sodium boiler hands back an empty can for a sodium can (it gave an empty bucket)", (c, a) -> {
            MethodNode m = a.method("onBlockActivated");
            if (m == null) return false;
            AbstractInsnNode fill = null;
            for (AbstractInsnNode i : code(m)) {
                if (i instanceof MethodInsnNode call && call.name.equals("addLiquid") && call.owner.endsWith("/TileEntitySodiumHeater")) {
                    if (fill != null) return false;
                    fill = i;
                }
            }
            if (fill == null) return false;
            AbstractInsnNode bucket = fill;
            while (bucket != null && !(bucket instanceof FieldInsnNode f && f.getOpcode() == Opcodes.GETSTATIC && f.name.equals("bucket"))) bucket = bucket.getNext();
            if (bucket == null) return false;
            AbstractInsnNode dup = prev(bucket), make = dup == null ? null : prev(dup), init = next(bucket);
            if (dup == null || dup.getOpcode() != Opcodes.DUP || !(make instanceof TypeInsnNode n) || n.getOpcode() != Opcodes.NEW
                    || !(init instanceof MethodInsnNode ctor) || !ctor.name.equals("<init>")) return false;
            String stack = n.desc;
            remove(m, make, dup);
            replace(m, bucket, new FieldInsnNode(Opcodes.GETSTATIC, P + "Auxiliary/ReactorStacks", "emptycan", "L" + stack + ";"));
            replace(m, init, new MethodInsnNode(Opcodes.INVOKEVIRTUAL, stack, "copy", "()L" + stack + ";", false));
            return true;
        }));
        all.add(PortFix.of(P + "Blocks/BlockDuct", "A charged magnetic pipe's arc starts at the pipe (it started at the aim offset, near the world origin)", (c, a) -> {
            MethodNode m = a.method("onEntityCollidedWithBlock");
            if (m == null) return false;
            String[] aims = {"getAimX", "getAimY", "getAimZ"};
            for (int k = 0; k < 3; k++) {
                AbstractInsnNode[] r = one(m, call(aims[k], "()F"), op(Opcodes.F2D));
                if (r == null) return false;
                after(m, r[1], iload(2 + k), insn(Opcodes.I2D), insn(Opcodes.DADD));
            }
            grow(m, 2, 0);
            return true;
        }));
        all.add(PortFix.of(P + "Items/ItemBlockLampMulti", "The creative tab's full tritium lamps hold ReactorCraft's tritium (\"rc tritium\"; they asked for \"tritium\")", (c, a) -> {
            MethodNode m = a.method("getSubItems");
            AbstractInsnNode[] r = one(m, ldc("tritium"), call("getFluid"));
            if (r == null) return false;
            replace(m, r[0], new LdcInsnNode("rc tritium"));
            return true;
        }));
        all.add(PortFix.of(P + "Blocks/BlockTritiumLamp$TileEntityTritiumLamp", "Only a lit tritium lamp ages (a never-lit lamp counted its lifespan from world time 0)", (c, a) -> {
            MethodNode m = a.method("updateEntity", "()V");
            AbstractInsnNode[] r = one(m, call("getTotalWorldTime"), op(Opcodes.ALOAD), field(Opcodes.GETFIELD, "createdTime"), op(Opcodes.LSUB));
            if (r == null) return false;
            replace(m, r[3], hook(HOOKS, "lampAge", "(JJ)J"));
            return true;
        }));
        return all;
    }
}
