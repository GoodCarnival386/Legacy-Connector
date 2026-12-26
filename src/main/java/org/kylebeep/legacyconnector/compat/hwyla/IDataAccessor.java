package org.kylebeep.legacyconnector.compat.hwyla;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Waila's view of the block the crosshair is on. */
public interface IDataAccessor {
    Level getWorld();

    Player getPlayer();

    Block getBlock();

    BlockState getBlockState();

    BlockEntity getTileEntity();

    HitResult getHitResult();

    BlockPos getPosition();

    Vec3 getRenderingPosition();

    CompoundTag getServerData();

    double getPartialFrame();

    Direction getSide();

    ItemStack getStack();
}
