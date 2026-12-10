package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSitesWorld;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.LegacyRails;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Minecarts ride mods' tracks (legacy {@code BlockRailBase} blocks): where the cart's 1.21 movement asks "is this a rail" and reads the rail block,
 * a legacy track counts as a rail and is read through {@code LegacyRailProxy}, which answers from the legacy track. Vanilla and modern rails are
 * untouched. The boost/brake flags of a track also pass 1.7.10 coremod hooks ({@code CoremodSitesWorld.RAIL_POWERED}, {@code RAIL_DEPOWERED}).
 */
@Mixin(AbstractMinecart.class)
public abstract class LegacyTrackMinecartMixin {
    @WrapOperation(method = {"tick", "getPos", "getPosOffs"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/BaseRailBlock;isRail(Lnet/minecraft/world/level/block/state/BlockState;)Z"), require = 0)
    private boolean legacyconnector$trackIsRail(BlockState state, Operation<Boolean> original) {
        return original.call(state) || LegacyRails.isTrack(state);
    }

    @WrapOperation(method = "getCurrentRailPosition", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/BaseRailBlock;isRail(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Z"), require = 0)
    private boolean legacyconnector$trackIsRailAt(Level level, BlockPos pos, Operation<Boolean> original) {
        return original.call(level, pos) || LegacyRails.isTrack(level.getBlockState(pos));
    }

    @WrapOperation(method = {"tick", "getPos", "getPosOffs", "getBlockSpeedFactor", "getMaxSpeedWithRail"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"), require = 0)
    private boolean legacyconnector$trackInRailsTag(BlockState state, TagKey<Block> tag, Operation<Boolean> original) {
        return original.call(state, tag) || tag == BlockTags.RAILS && LegacyRails.isTrack(state);
    }

    @WrapOperation(method = {"moveAlongTrack", "getPos", "getPosOffs", "getMaxSpeedWithRail"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getBlock()Lnet/minecraft/world/level/block/Block;"), require = 0)
    private Block legacyconnector$trackBlock(BlockState state, Operation<Block> original) {
        Block block = original.call(state);
        return block instanceof BaseRailBlock ? block : LegacyRails.railBlock(state);
    }

    @ModifyVariable(method = "moveAlongTrack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/vehicle/AbstractMinecart;getSlopeAdjustment()D"), ordinal = 0, require = 0)
    private boolean legacyconnector$trackBoost(boolean flag, BlockPos pos, BlockState state) {
        return CoremodSitesWorld.RAIL_POWERED.listed() ? LegacyRails.railFlag(CoremodSitesWorld.RAIL_POWERED, (AbstractMinecart) (Object) this, pos, state, flag) : flag;
    }

    @ModifyVariable(method = "moveAlongTrack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/vehicle/AbstractMinecart;getSlopeAdjustment()D"), ordinal = 1, require = 0)
    private boolean legacyconnector$trackBrake(boolean flag1, BlockPos pos, BlockState state) {
        return CoremodSitesWorld.RAIL_DEPOWERED.listed() ? LegacyRails.railFlag(CoremodSitesWorld.RAIL_DEPOWERED, (AbstractMinecart) (Object) this, pos, state, flag1) : flag1;
    }
}
