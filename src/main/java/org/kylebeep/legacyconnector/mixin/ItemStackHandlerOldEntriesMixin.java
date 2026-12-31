package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.kylebeep.legacyconnector.core.OldForgeStacks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Forge's {@code ItemStackHandler} is NeoForge's here, which reads today's stacks only: of a machine, a bag or a chest saved by the original game each slot
 * came back as one item without its tag. Such an entry is handed over in today's form ({@link OldForgeStacks#today}); any other is left alone.
 */
@Mixin(ItemStackHandler.class)
public abstract class ItemStackHandlerOldEntriesMixin {
    @ModifyArg(method = "deserializeNBT(Lnet/minecraft/core/HolderLookup$Provider;Lnet/minecraft/nbt/CompoundTag;)V", index = 1,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;parse(Lnet/minecraft/core/HolderLookup$Provider;Lnet/minecraft/nbt/Tag;)Ljava/util/Optional;"))
    private Tag legacyconnector$oldEntry(HolderLookup.Provider registries, Tag entry) {
        return entry instanceof CompoundTag c ? OldForgeStacks.today(c, registries) : entry;
    }
}
