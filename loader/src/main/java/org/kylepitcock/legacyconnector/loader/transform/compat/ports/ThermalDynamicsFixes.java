package org.kylepitcock.legacyconnector.loader.transform.compat.ports;

import static org.kylepitcock.legacyconnector.loader.transform.compat.ports.Asm.*;

import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/** MOD-SPECIFIC FIXES: Thermal Dynamics 1.2.x (1.7.10). */
final class ThermalDynamicsFixes {
    private static final String P = "cofh/thermaldynamics/";
    private static final String HOOKS = "ThermalDynamicsHooks";

    private ThermalDynamicsFixes() {}

    static List<PortFix> all() {
        return List.of(
                PortFix.of(P + "duct/item/ItemGrid", "Item duct grids tick once per tick (tickGrid called its parent twice)", (c, a) -> {
                    MethodNode m = a.method("tickGrid", "()V");
                    List<AbstractInsnNode[]> calls = find(m, op(Opcodes.ALOAD), call("tickGrid", "()V"));
                    if (calls.size() != 2 || calls.get(1)[1].getOpcode() != Opcodes.INVOKESPECIAL) return false;
                    remove(m, calls.get(1));
                    return true;
                }),
                PortFix.of(P + "duct/item/TravelingItem", "Items in item ducts keep their 'going to stuff' state across a save (written as gts, read as goingToStuff)", (c, a) -> {
                    int n = 0;
                    for (MethodNode m : c.methods) {
                        for (AbstractInsnNode[] r : find(m, ldc("goingToStuff"), call("getBoolean"))) {
                            ((org.objectweb.asm.tree.LdcInsnNode) r[0]).cst = "gts";
                            n++;
                        }
                    }
                    return n > 0;
                }),
                PortFix.of(P + "duct/fluid/TileFluidDuctFragile", "Fragile fluid ducts sync their temperature tint (the change test overwrote the new value with the old one)", (c, a) -> {
                    MethodNode m = a.method("sendOpaqueTempPacket", "()V");
                    AbstractInsnNode[] r = one(m, op(Opcodes.ALOAD), field(Opcodes.GETFIELD, "prevTemperature"), op(Opcodes.ISTORE));
                    if (r == null) return false;
                    FieldInsnNode get = (FieldInsnNode) r[1];
                    int temp = ((org.objectweb.asm.tree.VarInsnNode) r[2]).var;
                    replace(m, r[1], iload(temp));
                    replace(m, r[2], new FieldInsnNode(Opcodes.PUTFIELD, get.owner, get.name, get.desc));
                    return true;
                }),
                PortFix.of(P + "duct/energy/EnergyGrid", "An energy duct re-added to a grid gives its stored share once (it kept it and gave it again: an energy dupe)", (c, a) -> {
                    MethodNode m = a.method("addNode");
                    AbstractInsnNode[] r = one(m, op(Opcodes.ALOAD), field(Opcodes.GETFIELD, "energyForGrid"), call("modifyEnergyStored"));
                    if (r == null) return false;
                    FieldInsnNode get = (FieldInsnNode) r[1];
                    after(m, r[2], aload(((org.objectweb.asm.tree.VarInsnNode) r[0]).var), insn(Opcodes.ICONST_0),
                            new FieldInsnNode(Opcodes.PUTFIELD, get.owner, get.name, get.desc));
                    return true;
                }),
                PortFix.of(P + "block/AttachmentRegistry", "An unknown duct attachment id in a save reads as no attachment instead of breaking the chunk", (c, a) -> {
                    MethodNode m = a.method("createAttachment");
                    return throwTo(m, insn(Opcodes.ACONST_NULL), insn(Opcodes.ARETURN));
                }),
                PortFix.of(P + "duct/item/TileItemDuct", "getStuffedSide returns side 0 when no side is stuffed instead of throwing", (c, a) -> {
                    MethodNode m = a.method("getStuffedSide", "()B");
                    return throwTo(m, insn(Opcodes.ICONST_0), insn(Opcodes.IRETURN));
                }),
                PortFix.of(P + "duct/entity/EntityTransport", "A viaduct rider saved without a position loads with none (it drops off) instead of flying to 0,0,0", (c, a) -> {
                    MethodNode m = a.method("readEntityFromNBT");
                    AbstractInsnNode[] r = one(m, call("<init>", "(III)V"), field(Opcodes.PUTFIELD, "pos"));
                    if (r == null) return false;
                    FieldInsnNode put = (FieldInsnNode) r[1];
                    String tag = a.mcDesc("net/minecraft/nbt/NBTTagCompound");
                    after(m, r[1], aload(0), aload(1), aload(0), new FieldInsnNode(Opcodes.GETFIELD, put.owner, put.name, put.desc),
                            hook(HOOKS, "transportPos", "(" + tag + "Ljava/lang/Object;)Ljava/lang/Object;"),
                            new TypeInsnNode(Opcodes.CHECKCAST, org.objectweb.asm.Type.getType(put.desc).getInternalName()),
                            new FieldInsnNode(Opcodes.PUTFIELD, put.owner, put.name, put.desc));
                    grow(m, 3, 0);
                    return true;
                }),
                PortFix.of(P + "duct/attachments/filter/FilterLogic", "A filter saved without its flags keeps the default flags (it became an empty whitelist that moved nothing)", (c, a) -> {
                    MethodNode m = a.method("readFromNBT");
                    AbstractInsnNode[] r = one(m, ldc("Flags"), call("getByte"), call("handleFlagByte"));
                    if (r == null) return false;
                    replace(m, r[1], aload(0), hook(HOOKS, "filterFlags", "(" + a.mcDesc("net/minecraft/nbt/NBTTagCompound")
                            + "Ljava/lang/String;Ljava/lang/Object;)B"));
                    grow(m, 1, 0);
                    return true;
                }));
    }
}
