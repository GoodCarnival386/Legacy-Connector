package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.NeighborUpdater;
import net.neoforged.neoforge.event.level.BlockEvent.NeighborNotifyEvent;
import org.kylebeep.legacyconnector.v1_12_2.bridge.NeighbourNotices1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@code updateNeighborsAt} posts {@code NeighborNotifyEvent} and tells the neighbours whatever comes of it. 1.12.2 told nobody when a mod had cancelled the
 * event: so it is when a 1.12.2 mod does.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelNeighbourRefused1122Mixin {
    @WrapOperation(method = "updateNeighborsAt", at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/event/EventHooks;onNeighborNotify(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Ljava/util/EnumSet;Z)Lnet/neoforged/neoforge/event/level/BlockEvent$NeighborNotifyEvent;"))
    private NeighborNotifyEvent legacyconnector$keepEvent(Level level, BlockPos pos, BlockState state, EnumSet<Direction> sides, boolean force,
            Operation<NeighborNotifyEvent> original, @Share("posted") LocalRef<NeighborNotifyEvent> posted) {
        NeighborNotifyEvent event = original.call(level, pos, state, sides, force);
        posted.set(event);
        return event;
    }

    @WrapOperation(method = "updateNeighborsAt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/redstone/NeighborUpdater;updateNeighborsAtExceptFromFacing(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;Lnet/minecraft/core/Direction;)V"))
    private void legacyconnector$unlessRefused(NeighborUpdater updater, BlockPos pos, Block block, Direction skip, Operation<Void> original,
            @Share("posted") LocalRef<NeighborNotifyEvent> posted) {
        NeighborNotifyEvent event = posted.get();
        if (event == null || !NeighbourNotices1122.refused(event)) original.call(updater, pos, block, skip);
    }
}
