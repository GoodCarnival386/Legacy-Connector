package org.kylepitcock.legacyconnector.loader.transform.compat.ports;

import static org.kylepitcock.legacyconnector.loader.transform.compat.ports.Asm.*;

import java.util.ArrayList;
import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** MOD-SPECIFIC FIXES: GeoChests 1.2.x (1.7.10). */
final class GeoChestsFixes {
    private static final String TILE = "mod/geochests/GeoChestTileEntity";
    private static final String HOOKS = "GeoChestsHooks";

    private GeoChestsFixes() {}

    static List<PortFix> all() {
        return List.of(
                PortFix.of(TILE, "A geochest's stored entities match their types after every swap (the type list was never cleared, so entities came out as the wrong kind or again)", (c, a) -> {
                    MethodNode m = a.method("swapEntitiesOut", "()V");
                    AbstractInsnNode[] r = one(m, call("setEntitiesNBT"), op(Opcodes.ALOAD), field(Opcodes.GETFIELD, "m_entityNBTTemp"), call("clear"));
                    if (r == null || !a.hasField("m_entityClassTemp")) return false;
                    FieldInsnNode nbt = (FieldInsnNode) r[2];
                    after(m, r[3], aload(0), new FieldInsnNode(Opcodes.GETFIELD, nbt.owner, "m_entityClassTemp", nbt.desc),
                            new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/util/ArrayList", "clear", "()V", false));
                    return true;
                }),
                PortFix.of(TILE, "With Swap Down, a geochest's exclude ranges are shifted down with its cube (a nested chest's cube could be swapped twice)", (c, a) -> {
                    List<Object[]> hits = new ArrayList<>();
                    for (MethodNode m : c.methods) {
                        for (AbstractInsnNode[] r : find(m, i -> i instanceof MethodInsnNode mi && mi.name.equals("<init>") && mi.owner.endsWith("$Range3D"))) {
                            for (AbstractInsnNode i = r[0].getPrevious(); i != null; i = i.getPrevious()) {
                                if (i instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW) {
                                    if (!t.desc.endsWith("$Range3D")) return false;
                                    break;
                                }
                                if (i instanceof FieldInsnNode f && f.getOpcode() == Opcodes.GETFIELD && f.name.equals("m_kMin") && f.owner.equals(c.name)
                                        && prev(i) instanceof VarInsnNode v && v.getOpcode() == Opcodes.ALOAD && v.var == 0) {
                                    hits.add(new Object[] {m, f});
                                }
                            }
                        }
                    }
                    if (hits.isEmpty() || !a.hasField("m_digDown") || !a.hasField("m_size")) return false;
                    for (Object[] h : hits) replace((MethodNode) h[0], (AbstractInsnNode) h[1], hook(HOOKS, "cubeKMin", "(Ljava/lang/Object;)I"));
                    return true;
                }),
                PortFix.of(TILE, "An entity coming out of a geochest next to its live copy gets a fresh UUID (the world refused the duplicate and it was lost)", (c, a) -> {
                    MethodNode m = a.method("swapEntitiesOut", "()V");
                    AbstractInsnNode[] r = one(m, op(Opcodes.ALOAD), op(Opcodes.ALOAD), i -> i instanceof MethodInsnNode mi && mi.name.equals("readFromNBT")
                            && mi.owner.endsWith("/entity/Entity"));
                    if (r == null) return false;
                    String world = a.mcDesc("net/minecraft/world/World");
                    after(m, r[2], aload(0), new FieldInsnNode(Opcodes.GETFIELD, a.mc("net/minecraft/tileentity/TileEntity"), "worldObj", world),
                            aload(((VarInsnNode) r[0]).var), hook(HOOKS, "freshUuid", "(" + world + a.mcDesc("net/minecraft/entity/Entity") + ")V"));
                    grow(m, 2, 0);
                    return true;
                }));
    }
}
