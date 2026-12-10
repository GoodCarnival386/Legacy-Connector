package org.kylepitcock.legacyconnector.compat.enderio;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidRegistry;
import org.kylepitcock.legacyconnector.api.LegacyVersion;
import org.kylepitcock.legacyconnector.api.internal.Convert;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * MOD-SPECIFIC (Ender IO 1.7.10 and 1.12.2 side by side; keyed by package names, easy to remove). Ender IO's machine recipes work the same
 * way in both versions (inputs with slots and multipliers, outputs with chances and experience, an energy cost, a sag mill bonus type;
 * 1.12.2 only adds a machine tier, which these recipes leave open: {@code RecipeLevel.IGNORE}). So the newer machines are kept and the
 * older recipes are merged into them: every SAG Mill, Alloy Smelter, Slice'n'Splice and Vat recipe of Ender IO 1.7.10 (its XML configs and
 * what other mods sent it) is registered with the 1.12.2 machine, unless 1.12.2 already has a recipe for the same inputs (the newer one
 * wins). Items of 1.7.10 that are one item with a 1.12.2 one (core/VersionTwins) are the 1.12.2 item; fluids map by name.
 */
public final class EnderIOMachineMerge {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/EnderIOMachines");
    private static final String[] OLD = {"legacyconnector_relocated.sbs_1_7_10.", ""};
    private static final String[] NEW = {"", "legacyconnector_relocated.sbs_1_12_2."};
    private static final int MAX_ALTERNATIVES = 32;

    private final ClassLoader loader;
    private final String newPrefix;
    private final Class<?> recipe12, input12, iInput12, output12, bonus12, level12, machineInput12, nnList;
    private final Object ignore;
    private int added, kept, failed;

    private EnderIOMachineMerge(ClassLoader loader, String newPrefix) throws ReflectiveOperationException {
        this.loader = loader;
        this.newPrefix = newPrefix;
        String base = newPrefix + "crazypants.enderio.base.recipe.";
        recipe12 = Class.forName(base + "Recipe", true, loader);
        input12 = Class.forName(base + "RecipeInput", true, loader);
        iInput12 = Class.forName(base + "IRecipeInput", true, loader);
        output12 = Class.forName(base + "RecipeOutput", true, loader);
        bonus12 = Class.forName(base + "RecipeBonusType", true, loader);
        level12 = Class.forName(base + "RecipeLevel", true, loader);
        machineInput12 = Class.forName(base + "MachineRecipeInput", true, loader);
        nnList = Class.forName(newPrefix + "com.enderio.core.common.util.NNList", true, loader);
        ignore = constant(level12, "IGNORE");
    }

    /** After every legacy postInit, once the 1.12.2 fluids have modern fluids. */
    public static void apply() {
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        String oldPrefix = prefix(loader, OLD, "crazypants.enderio.machine.crusher.CrusherRecipeManager");
        String newPrefix = prefix(loader, NEW, "crazypants.enderio.base.recipe.sagmill.SagMillRecipeManager");
        if (oldPrefix == null || newPrefix == null) return;
        try {
            EnderIOMachineMerge m = new EnderIOMachineMerge(loader, newPrefix);
            String old = oldPrefix + "crazypants.enderio.machine.";
            String neu = newPrefix + "crazypants.enderio.base.recipe.";
            m.sagMill(instance(loader, old + "crusher.CrusherRecipeManager"), instance(loader, neu + "sagmill.SagMillRecipeManager"));
            m.manyToOne(instance(loader, old + "alloy.AlloyRecipeManager"), instance(loader, neu + "alloysmelter.AlloyRecipeManager"), true);
            m.manyToOne(instance(loader, old + "slicensplice.SliceAndSpliceRecipeManager"), instance(loader, neu + "slicensplice.SliceAndSpliceRecipeManager"), false);
            m.vat(instance(loader, old + "vat.VatRecipeManager"), instance(loader, neu + "vat.VatRecipeManager"));
            LOG.info("Ender IO 1.7.10 machine recipes merged into Ender IO 1.12.2: {} added, {} kept as 1.12.2 has its own, {} left out (no 1.12.2 item or fluid)",
                    m.added, m.kept, m.failed);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOG.warn("Merging Ender IO 1.7.10 machine recipes into 1.12.2 stopped: {}", e.toString());
        }
    }

    private static String prefix(ClassLoader loader, String[] prefixes, String name) {
        for (String p : prefixes) {
            try {
                Class.forName(p + name, false, loader);
                return p;
            } catch (ClassNotFoundException | LinkageError e) {
                // next
            }
        }
        return null;
    }

    private static Object instance(ClassLoader loader, String name) throws ReflectiveOperationException {
        return Class.forName(name, true, loader).getMethod("getInstance").invoke(null);
    }

    private static Object constant(Class<?> enumType, String name) {
        for (Object c : enumType.getEnumConstants()) if (((Enum<?>) c).name().equals(name)) return c;
        throw new IllegalArgumentException(enumType.getName() + "." + name);
    }

    // ------------------------------------------------------------------ machines

    private void sagMill(Object old, Object neu) throws ReflectiveOperationException {
        Method lookup = neu.getClass().getMethod("getRecipeForInput", level12, STACK12);
        Method add = neu.getClass().getMethod("addRecipe", recipe12);
        for (Object r : (List<?>) old.getClass().getMethod("getRecipes").invoke(old)) {
            Object[] inputs = (Object[]) r.getClass().getMethod("getInputs").invoke(r);
            if (inputs.length != 1) {
                failed++;
                continue;
            }
            // one 1.12.2 recipe per item the input stands for (an ore dictionary input lists them)
            for (Object stack : alternatives(inputs[0])) {
                if (lookup.invoke(neu, ignore, stack) != null) {
                    kept++;
                    continue;
                }
                Object converted = recipe(r, new Object[] {itemInput(inputs[0], stack)});
                if (converted == null) {
                    failed++;
                    continue;
                }
                add.invoke(neu, converted);
                added++;
            }
        }
    }

    private void manyToOne(Object old, Object neu, boolean alloy) throws ReflectiveOperationException {
        Method lookup = neu.getClass().getMethod("getRecipeForInputs", level12, nnList);
        Method addAlloy = alloy ? neu.getClass().getMethod("addRecipe", boolean.class, nnList, STACK12, int.class, float.class, level12) : null;
        Method addRecipe = alloy ? null : neu.getClass().getMethod("addRecipe", recipe12);
        for (Object r : (List<?>) old.getClass().getMethod("getRecipes").invoke(old)) {
            Object[] inputs = (Object[]) r.getClass().getMethod("getInputs").invoke(r);
            List<Object> converted = new ArrayList<>();
            @SuppressWarnings("unchecked") List<Object> probe = (List<Object>) nnList.getConstructor().newInstance();
            boolean ok = inputs.length > 0;
            for (Object in : inputs) {
                List<Object> alts = alternatives(in);
                if (alts.isEmpty()) {
                    ok = false;
                    break;
                }
                converted.add(itemInput(in, alts.get(0)));
                int slot = (Integer) in.getClass().getMethod("getSlotNumber").invoke(in);
                probe.add(machineInput12.getConstructor(int.class, STACK12).newInstance(Math.max(0, slot), alts.get(0)));
            }
            if (!ok || converted.contains(null)) {
                failed++;
                continue;
            }
            if (lookup.invoke(neu, ignore, probe) != null) {
                kept++;
                continue;
            }
            int energy = (Integer) r.getClass().getMethod("getEnergyRequired").invoke(r);
            if (alloy) {
                Object output = newer(r.getClass().getMethod("getOutput").invoke(r));
                if (output == null) {
                    failed++;
                    continue;
                }
                @SuppressWarnings("unchecked") List<Object> list = (List<Object>) nnList.getConstructor().newInstance();
                list.addAll(converted);
                float xp = experience(r);
                addAlloy.invoke(neu, true, list, output, energy, xp, ignore);
            } else {
                Object recipe = recipe(r, converted.toArray());
                if (recipe == null) {
                    failed++;
                    continue;
                }
                addRecipe.invoke(neu, recipe);
            }
            added++;
        }
    }

    private void vat(Object old, Object neu) throws ReflectiveOperationException {
        Set<String> known = new HashSet<>();
        for (Object r : (List<?>) neu.getClass().getMethod("getRecipes").invoke(neu)) known.add(vatKey(r));
        Method add = neu.getClass().getMethod("addRecipe", Class.forName(newPrefix + "crazypants.enderio.base.recipe.IRecipe", true, loader));
        for (Object r : (List<?>) old.getClass().getMethod("getRecipes").invoke(old)) {
            Object[] inputs = (Object[]) r.getClass().getMethod("getInputs").invoke(r);
            List<Object> converted = new ArrayList<>();
            boolean ok = true;
            for (Object in : inputs) {
                if ((Boolean) in.getClass().getMethod("isFluid").invoke(in)) {
                    Object fluid = newerFluid(in.getClass().getMethod("getFluidInput").invoke(in));
                    float mult = (Float) in.getClass().getMethod("getMulitplier").invoke(in);
                    if (fluid == null) ok = false;
                    else converted.add(input12.getConstructor(FLUID_STACK12, float.class).newInstance(fluid, mult));
                } else {
                    for (Object stack : alternatives(in)) {
                        Object i = itemInput(in, stack);
                        if (i != null) converted.add(i);
                    }
                }
            }
            Object recipe = ok ? recipe(r, converted.toArray()) : null;
            if (recipe == null) {
                failed++;
                continue;
            }
            if (!known.add(vatKey(recipe))) {
                kept++;
                continue;
            }
            add.invoke(neu, recipe);
            added++;
        }
    }

    /** A vat recipe by its fluids: input fluid name and output fluid name. */
    private static String vatKey(Object recipe) {
        StringBuilder key = new StringBuilder();
        try {
            for (Object in : (Object[]) recipe.getClass().getMethod("getInputs").invoke(recipe)) {
                if ((Boolean) in.getClass().getMethod("isFluid").invoke(in)) {
                    Object f = in.getClass().getMethod("getFluidInput").invoke(in);
                    key.append(fluidName(f)).append('>');
                }
            }
            for (Object out : (Object[]) recipe.getClass().getMethod("getOutputs").invoke(recipe)) {
                if ((Boolean) out.getClass().getMethod("isFluid").invoke(out)) key.append(fluidName(out.getClass().getMethod("getFluidOutput").invoke(out)));
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            return String.valueOf(System.identityHashCode(recipe));
        }
        return key.toString();
    }

    private static String fluidName(Object fluidStack) throws ReflectiveOperationException {
        if (fluidStack == null) return "";
        Object fluid = fluidStack.getClass().getMethod("getFluid").invoke(fluidStack);
        return fluid == null ? "" : (String) fluid.getClass().getMethod("getName").invoke(fluid);
    }

    // ------------------------------------------------------------------ conversion

    private static final Class<?> STACK12 = legacyconnector.v1_12_2.net.minecraft.item.ItemStack.class;
    private static final Class<?> FLUID_STACK12 = legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidStack.class;

    /** A 1.12.2 recipe with the old recipe's outputs, energy and bonus type, open to every machine tier; null if an output has no 1.12.2 form. */
    private Object recipe(Object old, Object[] inputs) throws ReflectiveOperationException {
        List<Object> outputs = new ArrayList<>();
        for (Object out : (Object[]) old.getClass().getMethod("getOutputs").invoke(old)) {
            Object o = output(out);
            if (o == null) return null;
            outputs.add(o);
        }
        int energy = (Integer) old.getClass().getMethod("getEnergyRequired").invoke(old);
        Object bonus = constant(bonus12, ((Enum<?>) old.getClass().getMethod("getBonusType").invoke(old)).name());
        Object in = java.lang.reflect.Array.newInstance(iInput12, inputs.length);
        for (int i = 0; i < inputs.length; i++) java.lang.reflect.Array.set(in, i, inputs[i]);
        Object outs = java.lang.reflect.Array.newInstance(output12, outputs.size());
        for (int i = 0; i < outputs.size(); i++) java.lang.reflect.Array.set(outs, i, outputs.get(i));
        return recipe12.getConstructor(in.getClass(), outs.getClass(), int.class, bonus12, level12).newInstance(in, outs, energy, bonus, ignore);
    }

    private Object output(Object out) throws ReflectiveOperationException {
        Class<?> c = out.getClass();
        if ((Boolean) c.getMethod("isFluid").invoke(out)) {
            Object fluid = newerFluid(c.getMethod("getFluidOutput").invoke(out));
            return fluid == null ? null : output12.getConstructor(FLUID_STACK12).newInstance(fluid);
        }
        Object stack = newer(c.getMethod("getOutput").invoke(out));
        if (stack == null) return null;
        float chance = (Float) c.getMethod("getChance").invoke(out);
        float xp = (Float) c.getMethod("getExperiance").invoke(out);
        return output12.getConstructor(STACK12, float.class, float.class).newInstance(stack, chance, xp);
    }

    /** The 1.12.2 input for one item the old input stands for, with its slot and multiplier. */
    private Object itemInput(Object old, Object stack) throws ReflectiveOperationException {
        if (stack == null) return null;
        float mult = (Float) old.getClass().getMethod("getMulitplier").invoke(old);
        int slot = (Integer) old.getClass().getMethod("getSlotNumber").invoke(old);
        return input12.getConstructor(STACK12, boolean.class, float.class, int.class).newInstance(stack, true, mult, slot);
    }

    /** The 1.12.2 stacks an old input stands for (its ore dictionary alternatives, at most {@value #MAX_ALTERNATIVES}). */
    private List<Object> alternatives(Object old) throws ReflectiveOperationException {
        List<Object> out = new ArrayList<>();
        Object[] stacks = (Object[]) old.getClass().getMethod("getEquivelentInputs").invoke(old);
        if (stacks == null || stacks.length == 0) stacks = new Object[] {old.getClass().getMethod("getInput").invoke(old)};
        for (Object s : stacks) {
            Object n = newer(s);
            if (n != null) out.add(n);
            if (out.size() >= MAX_ALTERNATIVES) break;
        }
        return out;
    }

    private static float experience(Object recipe) {
        try {
            for (Object out : (Object[]) recipe.getClass().getMethod("getOutputs").invoke(recipe)) {
                return (Float) out.getClass().getMethod("getExperiance").invoke(out);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            // none
        }
        return 0f;
    }

    /** The 1.12.2 stack for a 1.7.10 one: the paired 1.12.2 item where there is one. */
    private static Object newer(Object legacy) {
        if (!(legacy instanceof legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack)) return null;
        var modern = legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$toModern(stack).copy();
        if (modern.isEmpty()) return null;
        modern = org.kylepitcock.legacyconnector.core.VersionTwins.result(modern);
        var out = (legacyconnector.v1_12_2.net.minecraft.item.ItemStack) Convert.itemToLegacy(modern, LegacyVersion.V1_12_2);
        return out == null || out.isEmpty() ? null : out;
    }

    /** The 1.12.2 fluid stack for a 1.7.10 one, by fluid name. */
    private static Object newerFluid(Object legacy) {
        if (!(legacy instanceof legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidStack stack) || stack.getFluid() == null) return null;
        String name = stack.getFluid().getName();
        for (String candidate : new String[] {name, name.replace('.', '_'), name.replaceFirst("\\.molten$", "")}) {
            var f = FluidRegistry.getFluid(candidate);
            if (f != null) return new legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidStack(f, stack.amount);
        }
        return null;
    }
}
