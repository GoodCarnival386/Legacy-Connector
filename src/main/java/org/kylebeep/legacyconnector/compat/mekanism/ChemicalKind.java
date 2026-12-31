package org.kylebeep.legacyconnector.compat.mekanism;

import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalStack;

/**
 * The four chemical classes of Mekanism 10.4 (1.20.1), which 10.7 (1.21.1) merged into one class without a field that tells them apart. What is left of
 * them is how the merged builder makes them: a slurry has its ore tag or a texture below {@code slurry/}, an infuse type one below
 * {@code infuse_type/}, a pigment one below {@code pigment/}; any other chemical was a gas. (A mod's infuse type or pigment with a texture of its own
 * elsewhere counts as a gas.)
 */
public enum ChemicalKind {
    // the order of Mekanism 10.4's ChemicalType: its number travels in packets
    GAS("gasName"), INFUSION("infuseTypeName"), PIGMENT("pigmentName"), SLURRY("slurryName");

    /** The NBT key a chemical of this kind was saved under. */
    final String nbtKey;

    ChemicalKind(String nbtKey) {
        this.nbtKey = nbtKey;
    }

    /** The kind of a chemical; the empty one, which each of the four registries had, counts as a gas ({@link #matches} takes it for every kind). */
    public static ChemicalKind of(Chemical chemical) {
        return of(chemical.getIcon() == null ? "" : chemical.getIcon().getPath(), chemical.getOreTag() != null);
    }

    static ChemicalKind of(String texture, boolean oreTag) {
        if (oreTag || texture.startsWith("slurry/")) return SLURRY;
        if (texture.startsWith("infuse_type/")) return INFUSION;
        return texture.startsWith("pigment/") ? PIGMENT : GAS;
    }

    /** Whether the chemical would have been of this kind's class: the empty one is, as each kind had its own. */
    public boolean matches(Chemical chemical) {
        return chemical.isEmptyType() || of(chemical) == this;
    }

    public boolean matches(ChemicalStack stack) {
        return stack.isEmpty() || matches(stack.getChemical());
    }

    // ---- x instanceof Gas / GasStack, ... of the 1.20.1 classes (the loader's MergedTypeTests1201)

    private boolean test(Object o) {
        return o instanceof Chemical c ? matches(c) : o instanceof ChemicalStack s && matches(s);
    }

    public static boolean isGas(Object o) {
        return o instanceof Chemical && GAS.test(o);
    }

    public static boolean isInfusion(Object o) {
        return o instanceof Chemical && INFUSION.test(o);
    }

    public static boolean isPigment(Object o) {
        return o instanceof Chemical && PIGMENT.test(o);
    }

    public static boolean isSlurry(Object o) {
        return o instanceof Chemical && SLURRY.test(o);
    }

    public static boolean isGasStack(Object o) {
        return o instanceof ChemicalStack && GAS.test(o);
    }

    public static boolean isInfusionStack(Object o) {
        return o instanceof ChemicalStack && INFUSION.test(o);
    }

    public static boolean isPigmentStack(Object o) {
        return o instanceof ChemicalStack && PIGMENT.test(o);
    }

    public static boolean isSlurryStack(Object o) {
        return o instanceof ChemicalStack && SLURRY.test(o);
    }
}
