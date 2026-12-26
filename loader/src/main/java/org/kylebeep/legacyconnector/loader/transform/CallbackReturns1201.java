package org.kylebeep.legacyconnector.loader.transform;

import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The return value of a mixin handler ({@code CallbackInfoReturnable<T>}) where translated code knows {@code T} as a layer class that is not the game's:
 * {@code getReturnValue()} hands the handler the game's object and {@code setReturnValue(value)} gives the game whatever the handler built, both typed
 * Object, so no cast-site or call-site rule saw them. Placebo's handler of {@code BlockModelShaper.stateToModelLocation} cast the game's model location
 * record to the legacy class: a ClassCastException inside the model reload, the first resource reload failed and was rolled back. In a handler whose
 * callback names one of {@link #RETYPED} the value read is converted to the layer's class and the value given back to the game's.
 *
 * <p>{@link #RETYPED} lists the layer classes that are not subclasses of the game's class they stand for (stand-ins that are subclasses pass as they
 * are); a new such stand-in that a game method returns gets its row.</p>
 *
 * <p>{@link #CHANGED} lists game methods that return another class since the mod's version ({@code SplashManager.getSplash}: a String until 1.19.2): there
 * the class the handler names is a common one, so the row counts only in a mixin of the class that has the method.</p>
 */
final class CallbackReturns1201 {
    static final String CIR = "org/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable";
    static final String MIG = "org/kylebeep/legacyconnector/v1_20_1/migrate/";

    /** {@code T} as translated code names it; the helper (owner, from-the-game method or null, to-the-game method or null; all {@code (Object)}). */
    record Retyped(String type, String owner, String fromGame, String toGame) {}

    static final List<Retyped> RETYPED = List.of(
            // 1.20.1's ModelResourceLocation (a ResourceLocation) vs 1.21.1's record
            new Retyped(MIG + "LegacyModelResourceLocation", MIG + "ModelLocationCompat", "fromReturnValue", "toReturnValue"),
            // Forge 1.18.2's ForgeModelBakery (a ModelBakery then) vs the game's bakery; a cast of the value read is converted by StandInCoercions1201
            new Retyped(StandInCoercions1201.FMB, StandInCoercions1201.FMB, "fromBakery", "toBakery"),
            new Retyped(StandInCoercions1201.BAKERY, StandInCoercions1201.FMB, null, "toBakery"),
            // a mod's own model data (Forge 1.18.2's IModelData) vs the final ModelData; a cast of the value read unboxes (ModelData1182Pass)
            new Retyped(ModelData1182Pass.MODEL_DATA, ModelData1182Pass.BOX, null, "box"));

    /** A row for the handlers in a mixin of {@code target} alone. */
    record Changed(String target, Retyped row) {}

    static final List<Changed> CHANGED = List.of(
            new Changed("net/minecraft/client/resources/SplashManager", new Retyped("java/lang/String",
                    "org/kylebeep/legacyconnector/v1_19_2/migrate/Splashes1192", "fromReturnValue", "toReturnValue")));

    private CallbackReturns1201() {}

    static int apply(ClassNode node) {
        int n = 0;
        List<Retyped> changed = List.of();
        for (Changed c : CHANGED) if (SoftLink1201.mixinTargets(node).contains(c.target())) changed = List.of(c.row());
        for (MethodNode m : node.methods) {
            if (m.instructions == null || m.signature == null) continue;
            Retyped r = retyped(m.signature, RETYPED);
            if (r == null) r = retyped(m.signature, changed);
            if (r == null) continue;
            for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (!(insn instanceof MethodInsnNode mi) || !mi.owner.equals(CIR)) continue;
                if (r.fromGame() != null && mi.name.equals("getReturnValue") && mi.desc.equals("()Ljava/lang/Object;")) {
                    MethodInsnNode conv = convert(r, r.fromGame());
                    m.instructions.insert(mi, conv);
                    insn = conv;
                    n++;
                } else if (r.toGame() != null && mi.name.equals("setReturnValue") && mi.desc.equals("(Ljava/lang/Object;)V")) {
                    m.instructions.insertBefore(mi, convert(r, r.toGame()));
                    n++;
                }
            }
        }
        return n;
    }

    /** The one retyped {@code T} of the handler's callback; null when there is none, or more than one callback (which one a call is on is not known). */
    static Retyped retyped(String signature, List<Retyped> rows) {
        int first = signature.indexOf("L" + CIR + "<");
        if (first < 0 || signature.indexOf("L" + CIR + "<", first + 1) >= 0) return null;
        for (Retyped r : rows) if (signature.startsWith("L" + CIR + "<L" + r.type() + ";>;", first)) return r;
        return null;
    }

    private static MethodInsnNode convert(Retyped r, String method) {
        String ret = r.owner().equals(StandInCoercions1201.FMB) || r.owner().equals(ModelData1182Pass.BOX) ? helperReturn(r.owner(), method) : "Ljava/lang/Object;";
        return new MethodInsnNode(Opcodes.INVOKESTATIC, r.owner(), method, "(Ljava/lang/Object;)" + ret, false);
    }

    private static String helperReturn(String owner, String method) {
        if (owner.equals(ModelData1182Pass.BOX)) return "L" + ModelData1182Pass.MODEL_DATA + ";";
        return method.equals("toBakery") ? "L" + StandInCoercions1201.BAKERY + ";" : "L" + StandInCoercions1201.FMB + ";";
    }
}
