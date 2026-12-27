package org.kylebeep.legacyconnector.loader.transform;

import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Two things a 1.2.5 client build relies on that 1.4.7, whose layer it runs on, does another way.
 * <ul>
 * <li>{@code RenderBlocks} drew a face or a standard block in the size the BLOCK had at that moment ({@code block.minX} and so on); since 1.4 it takes the
 * renderer's own bounds, which nobody sets for a renderer that only knows {@code block.setBlockBounds}: IC2's cables came out as whole blocks.</li>
 * <li>FML 2's client told its tick handlers of a world tick with (render time, game, world), its server with (world) only.</li>
 * </ul>
 * Both calls go to {@code Client125Calls}.
 */
public final class Client125 {
    private Client125() {}

    static final String CALLS = "org/kylebeep/legacyconnector/v1_6_4/bridge/Client125Calls";
    static final String REDIRECTS = "org/kylebeep/legacyconnector/v1_6_4/bridge/Redirects125";
    static final String RENDERER = "legacyconnector/v1_7_10/net/minecraft/client/renderer/RenderBlocks";

    private static final Set<String> SIZED = Set.of("renderBottomFace", "renderTopFace", "renderEastFace", "renderWestFace", "renderNorthFace", "renderSouthFace",
            "renderStandardBlock", "renderStandardBlockWithAmbientOcclusion", "renderStandardBlockWithColorMultiplier");

    /** @param client whether the jar is a client build (a server build's tick handlers get FML's server form) */
    public static int apply(ClassNode node, boolean client) {
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode insn : m.instructions.toArray()) {
                if (!(insn instanceof MethodInsnNode call)) continue;
                if (call.getOpcode() == Opcodes.INVOKEVIRTUAL && call.owner.equals(RENDERER) && SIZED.contains(call.name)) {
                    m.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, CALLS, call.name, "(L" + RENDERER + ";" + call.desc.substring(1), false));
                    n++;
                } else if (client && call.owner.equals(REDIRECTS) && call.name.equals("registerTickHandler")) {
                    call.owner = CALLS;
                    n++;
                }
            }
        }
        return n;
    }
}
