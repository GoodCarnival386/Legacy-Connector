package org.kylebeep.legacyconnector.mixin;

import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** {@code block.getDrops(state, params)}, public before 1.21 (v1_19_2/migrate/Loot1192). */
@Mixin(BlockBehaviour.class)
public interface BlockDropsInvoker1192 {
    @Invoker("getDrops")
    List<ItemStack> legacyconnector$getDrops(BlockState state, LootParams.Builder params);
}
