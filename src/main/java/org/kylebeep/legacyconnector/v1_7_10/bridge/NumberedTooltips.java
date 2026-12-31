package org.kylebeep.legacyconnector.v1_7_10.bridge;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;

/**
 * An item's tooltip as 1.7.10 wrote it, for the present game's own reader: {@code "value":"{id:280s,Count:3b,Damage:0s,}"}, the item by its number and lists
 * with their places ({@code [0:...,1:...,]}). An old mod gets this text from {@code componentToJson}, or writes it itself, and gives it to {@code /tellraw}, a
 * sign or a book; the game refused the whole text for it. The text stays as the old game wrote it, for the mods that read it back.
 */
public final class NumberedTooltips {
    private NumberedTooltips() {}

    /** {@code refused}, what the game's reader said, unless {@code text} names an item by its number. */
    public static DataResult<HoverEvent.ItemStackInfo> read(DataResult<HoverEvent.ItemStackInfo> refused, Component text, RegistryOps<?> ops) {
        try {
            ItemStack stack = legacyconnector.v1_7_10.net.minecraft.event.HoverEvent.mcc$byNumber(text.getString());
            if (stack.isEmpty()) return refused;
            DynamicOps<Tag> nbt = ops != null ? ops.withParent(NbtOps.INSTANCE) : NbtOps.INSTANCE;
            // a text that cannot be written would cost every player it is sent to the connection
            if (ItemStack.CODEC.encodeStart(nbt, stack).isError()) return refused;
            return DataResult.success(new HoverEvent.ItemStackInfo(stack.copy()));
        } catch (RuntimeException | LinkageError e) {
            return refused;
        }
    }
}
