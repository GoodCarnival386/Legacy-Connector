package org.kylebeep.legacyconnector.loader.transform;

import java.util.List;
import java.util.Map;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * A legacy event whose class is hosted by a NeoForge class that is posted for more than the old event was: a method taking it returns at once
 * unless the event is one of those the old event meant. Runs on the class as the mod wrote it (the old name tells which event it meant), before
 * the names are changed. Rows:
 * <ul>
 *   <li>{@code AdvancementEvent}, up to 1.19.2: posted when a player earned an advancement. Today's class is also the parent of the progress
 *       event (every criterion granted or revoked), so a mod's "slot unlocked" toast showed twice.</li>
 *   <li>{@code EnderTeleportEvent}, up to 1.16.5: endermen, shulkers, ender pearls and chorus fruit. Hosted by {@code EntityTeleportEvent},
 *       which {@code /teleport} and {@code /spreadplayers} post too: a mod that stops teleporting stopped the commands.</li>
 * </ul>
 */
final class NarrowedEvents extends ClassVisitor {
    private static final String ADVANCEMENT = "net/neoforged/neoforge/event/entity/player/AdvancementEvent$";
    private static final String TELEPORT = "net/neoforged/neoforge/event/entity/EntityTeleportEvent$";
    /** Method descriptor as the mod wrote it, to the host classes the old event covered. */
    private static final Map<String, List<String>> ROWS = Map.of(
            "(Lnet/minecraftforge/event/entity/player/AdvancementEvent;)V", List.of(ADVANCEMENT + "AdvancementEarnEvent"),
            "(Lnet/minecraftforge/event/entity/living/EnderTeleportEvent;)V",
            List.of(TELEPORT + "EnderEntity", TELEPORT + "EnderPearl", TELEPORT + "ChorusFruit"));

    NarrowedEvents(ClassVisitor next) {
        super(Opcodes.ASM9, next);
    }

    @Override
    public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
        MethodVisitor mv = super.visitMethod(access, name, desc, signature, exceptions);
        List<String> meant = ROWS.get(desc);
        if (mv == null || meant == null || (access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0) return mv;
        int event = (access & Opcodes.ACC_STATIC) != 0 ? 0 : 1;
        return new MethodVisitor(Opcodes.ASM9, mv) {
            @Override
            public void visitCode() {
                super.visitCode();
                Label run = new Label();
                for (String type : meant) {
                    super.visitVarInsn(Opcodes.ALOAD, event);
                    super.visitTypeInsn(Opcodes.INSTANCEOF, type);
                    super.visitJumpInsn(Opcodes.IFNE, run);
                }
                super.visitInsn(Opcodes.RETURN);
                super.visitLabel(run);
                super.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                super.visitInsn(Opcodes.NOP); // the method may begin with a jump target of its own, which has its own frame
            }

            @Override
            public void visitMaxs(int maxStack, int maxLocals) {
                super.visitMaxs(Math.max(maxStack, 1), maxLocals);
            }
        };
    }
}
