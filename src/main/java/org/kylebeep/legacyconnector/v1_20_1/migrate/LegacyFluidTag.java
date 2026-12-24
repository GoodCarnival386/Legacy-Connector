package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * The tag of a Forge fluid stack (1.14.4 to 1.20.1): {@code FluidName}, {@code Amount} and, when the stack has one, {@code Tag}, written into the tag the
 * caller gives. Mods pass the tag of their block entity itself, so 1.21.1's {@code id} and {@code amount} cannot stand in: the game writes the block
 * entity's own {@code id} over the fluid's right afterwards, and the fluid was gone after every save. Mods also read {@code FluidName} themselves.
 * <p>
 * Data components beyond the custom data ({@code Tag}) did not exist then; a stack that has some keeps them under a key of the layer's own.
 * Reading also takes 1.21.1's form, which earlier builds of the layer wrote.
 */
public final class LegacyFluidTag {
    private static final String COMPONENTS = "legacyconnector:components";

    /** Whether a tank's class leaves {@code writeToNBT} to NeoForge's own (a translated mod's override is reached through its bridge of that method). */
    private static final ClassValue<Boolean> PLAIN = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            for (Class<?> c = type; c != null && c != FluidTank.class; c = c.getSuperclass()) {
                try {
                    org.kylebeep.legacyconnector.util.Declared.method(c, "writeToNBT", HolderLookup.Provider.class, CompoundTag.class);
                    return false;
                } catch (NoSuchMethodException next) {
                    // asks the parent
                } catch (LinkageError unreadable) {
                    return false;
                }
            }
            return true;
        }
    };

    private LegacyFluidTag() {}

    public static boolean plainTank(FluidTank tank) {
        return PLAIN.get(tank.getClass());
    }

    /** {@code stack.writeToNBT(tag)}; an empty stack is written as {@code minecraft:empty}, which clears what the tag said before. */
    public static CompoundTag write(FluidStack stack, CompoundTag tag, HolderLookup.Provider registries) {
        tag.putString("FluidName", BuiltInRegistries.FLUID.getKey(stack.getFluid()).toString());
        tag.putInt("Amount", stack.getAmount());
        if (stack.isEmpty()) return tag;
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data != null) tag.put("Tag", data.copyTag());
        DataComponentPatch others = stack.getComponentsPatch().forget(type -> type == DataComponents.CUSTOM_DATA);
        if (!others.isEmpty()) {
            DataComponentPatch.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), others).ifSuccess(t -> tag.put(COMPONENTS, t));
        }
        return tag;
    }

    /** {@code FluidStack.loadFluidStackFromNBT(tag)}: silently empty for a tag that holds no fluid. */
    public static FluidStack read(CompoundTag tag, HolderLookup.Provider registries) {
        if (tag == null) return FluidStack.EMPTY;
        if (!tag.contains("FluidName", Tag.TAG_STRING)) {
            // the id of a block entity's own tag is no fluid
            return tag.contains("amount", Tag.TAG_ANY_NUMERIC) && fluid(tag.getString("id")) != Fluids.EMPTY ? FluidStack.parseOptional(registries, tag) : FluidStack.EMPTY;
        }
        Fluid fluid = fluid(tag.getString("FluidName"));
        int amount = tag.getInt("Amount");
        if (fluid == Fluids.EMPTY || amount <= 0) return FluidStack.EMPTY;
        FluidStack stack = new FluidStack(fluid, amount);
        if (tag.contains(COMPONENTS, Tag.TAG_COMPOUND)) {
            DataComponentPatch.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get(COMPONENTS)).ifSuccess(stack::applyComponents);
        }
        if (tag.contains("Tag", Tag.TAG_COMPOUND)) stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag.getCompound("Tag")));
        return stack;
    }

    private static Fluid fluid(String name) {
        ResourceLocation id = name.isEmpty() ? null : ResourceLocation.tryParse(name);
        return id == null ? Fluids.EMPTY : BuiltInRegistries.FLUID.getOptional(id).orElse(Fluids.EMPTY);
    }
}
