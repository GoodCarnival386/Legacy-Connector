package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.MinecartItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.LegacyRails;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Minecart items place carts on mods' tracks (legacy {@code BlockRailBase} blocks) as on rails. */
@Mixin(MinecartItem.class)
public abstract class LegacyTrackMinecartItemMixin {
    @WrapOperation(method = "useOn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"), require = 0)
    private boolean legacyconnector$trackInRailsTag(BlockState state, TagKey<Block> tag, Operation<Boolean> original) {
        return original.call(state, tag) || tag == BlockTags.RAILS && LegacyRails.isTrack(state);
    }
}
