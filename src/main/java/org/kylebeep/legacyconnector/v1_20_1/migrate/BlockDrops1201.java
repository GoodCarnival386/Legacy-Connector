package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/**
 * Forge 1.20.1's {@code Block.dropResources(state, level, pos, blockEntity, entity, tool, dropXp)}. 1.21.1 has the method without the flag, and it always
 * gives the experience: a machine that broke a block with the flag off (it keeps the experience to itself) would give it twice.
 */
public final class BlockDrops1201 {
    private BlockDrops1201() {}

    public static void dropResources(BlockState state, Level level, BlockPos pos, BlockEntity blockEntity, Entity breaker, ItemStack tool, boolean dropXp) {
        if (dropXp || !(level instanceof ServerLevel server)) {
            Block.dropResources(state, level, pos, blockEntity, breaker, tool);
            return;
        }
        // the 1.21.1 method step by step, with the event's experience set to none before the other mods see it
        List<ItemEntity> drops = new ArrayList<>();
        for (ItemStack stack : Block.getDrops(state, server, pos, blockEntity, breaker, tool)) {
            ItemEntity item = item(server, pos, stack);
            if (item != null) drops.add(item);
        }
        BlockDropsEvent event = new BlockDropsEvent(server, pos, state, blockEntity, drops, breaker, tool);
        event.setDroppedExperience(0);
        NeoForge.EVENT_BUS.post(event);
        if (event.isCanceled()) return;
        for (ItemEntity item : event.getDrops()) server.addFreshEntity(item);
        state.spawnAfterBreak(server, pos, tool, false);
        if (event.getDroppedExperience() > 0) state.getBlock().popExperience(server, pos, event.getDroppedExperience());
    }

    /** What {@code Block.popResource} would put into the level, or null. */
    private static ItemEntity item(ServerLevel level, BlockPos pos, ItemStack stack) {
        if (stack.isEmpty() || !level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS) || level.restoringBlockSnapshots) return null;
        double half = EntityType.ITEM.getHeight() / 2.0;
        double x = pos.getX() + 0.5 + Mth.nextDouble(level.random, -0.25, 0.25);
        double y = pos.getY() + 0.5 + Mth.nextDouble(level.random, -0.25, 0.25) - half;
        double z = pos.getZ() + 0.5 + Mth.nextDouble(level.random, -0.25, 0.25);
        ItemEntity item = new ItemEntity(level, x, y, z, stack);
        item.setDefaultPickUpDelay();
        return item;
    }
}
