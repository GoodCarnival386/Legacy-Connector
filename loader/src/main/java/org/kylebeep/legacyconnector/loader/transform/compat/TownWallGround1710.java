package org.kylebeep.legacyconnector.loader.transform.compat;

import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * MOD-SPECIFIC (Witchery 1.7.10), kept isolated so it is easy to remove. {@code placeWalls} begins every column of a town wall at the height of one
 * post and takes the top from the columns before it, which works on flat land only. Three values are asked from the runtime's
 * {@code compat.mods.witchery.TownWallHooks} instead: where a column's search for the ground begins and ends, and its top. All else, the blocks, the gates,
 * the guards and what the wall may replace, stays the mod's own code. A build of the mod whose method looks different is left alone.
 */
public final class TownWallGround1710 implements Opcodes {
    static final String OWNER = "com/emoniph/witchery/worldgen/WorldHandlerVillageDistrict$Wall";
    static final String HOOKS = "org/kylebeep/legacyconnector/compat/mods/witchery/TownWallHooks";
    /** Local variables of {@code placeWalls} in 0.24.1: the grid and its place in the world, the column, its start, its foot and its top. */
    private static final int GRID = 11, MIN_X = 7, MIN_Z = 8, I = 21, J = 22, X = 31, Z = 32, POST_Y = 3, Y = 34, TOP = 36, FOOT = 38;

    private TownWallGround1710() {}

    /** @return 3 when all values are asked, 0 when nothing was changed */
    public static int apply(ClassNode node, LegacyVersion version) {
        if (version != LegacyVersion.V1_7_10 || !node.name.equals(OWNER)) return 0;
        String world = "L" + version.linkPrefix() + "net/minecraft/world/World;";
        for (MethodNode m : node.methods) {
            if (!m.name.equals("placeWalls") || !m.desc.startsWith("(" + world + "Ljava/util/List;III")) continue;
            AbstractInsnNode start = only(m, new int[][] {{ILOAD, POST_Y}, {ISTORE, Y}}), top = only(m, new int[][] {{ILOAD, Y}, {ISTORE, FOOT}});
            AbstractInsnNode search = only(m, new int[][] {{ILOAD, Y}, {ICONST_1, -1}, {IF_ICMPLE, -1}});
            if (start == null || top == null || search == null || only(m, new int[][] {{ILOAD, MIN_X}, {ILOAD, I}, {IADD, -1}, {ISTORE, X}}) == null
                    || only(m, new int[][] {{ILOAD, MIN_Z}, {ILOAD, J}, {IADD, -1}, {ISTORE, Z}}) == null) return 0;
            InsnList from = new InsnList();
            from.add(new VarInsnNode(ALOAD, 0));
            from.add(new VarInsnNode(ALOAD, GRID));
            for (int local : new int[] {I, J, MIN_X, MIN_Z}) from.add(new VarInsnNode(ILOAD, local));
            m.instructions.insertBefore(start, from);
            m.instructions.insert(start, new MethodInsnNode(INVOKESTATIC, HOOKS, "start", "(" + world + "[[BIIIII)I", false));
            InsnList height = new InsnList();
            height.add(new VarInsnNode(ALOAD, GRID));
            for (int local : new int[] {I, J, Y, TOP}) height.add(new VarInsnNode(ILOAD, local));
            height.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "top", "([[BIIII)I", false));
            height.add(new VarInsnNode(ISTORE, TOP));
            m.instructions.insertBefore(top, height);
            AbstractInsnNode end = search.getNext();
            while (end.getOpcode() != ICONST_1) end = end.getNext();
            InsnList floor = new InsnList();
            floor.add(new VarInsnNode(ALOAD, GRID));
            floor.add(new VarInsnNode(ILOAD, I));
            floor.add(new VarInsnNode(ILOAD, J));
            floor.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "floor", "([[BII)I", false));
            m.instructions.insertBefore(end, floor);
            m.instructions.remove(end);
            m.maxStack = Math.max(m.maxStack, 7);
            return 3;
        }
        return 0;
    }

    /** The first instruction of the one place with these opcodes and locals (-1: an instruction without one), or null. */
    private static AbstractInsnNode only(MethodNode m, int[][] shape) {
        AbstractInsnNode found = null;
        for (AbstractInsnNode first : m.instructions) {
            AbstractInsnNode at = first;
            boolean same = first.getOpcode() >= 0;
            for (int k = 0; same && k < shape.length; k++) {
                if (k > 0) {
                    do at = at.getNext(); while (at != null && at.getOpcode() < 0);
                }
                same = at != null && at.getOpcode() == shape[k][0] && (shape[k][1] < 0 ? !(at instanceof VarInsnNode) : ((VarInsnNode) at).var == shape[k][1]);
            }
            if (!same) continue;
            if (found != null) return null;
            found = first;
        }
        return found;
    }
}
