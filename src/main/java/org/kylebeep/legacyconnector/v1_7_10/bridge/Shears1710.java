package org.kylebeep.legacyconnector.v1_7_10.bridge;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.enchantment.Enchantment;
import legacyconnector.v1_7_10.net.minecraft.enchantment.EnchantmentHelper;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraftforge.common.IShearable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyBlockAdapter;
import org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyItemHolder;

/**
 * Forge 1.7.10's {@code ItemShears.onBlockStartBreak}: a block that is {@link IShearable} gives what it says when shears break it. The block was asked
 * while it still stood (leaves and grass read their kind from the world, which is air once the drops are made), and its ordinary drops came as well.
 */
final class Shears1710 {
    private record Sheared(Level level, BlockPos pos, BlockState state, List<net.minecraft.world.item.ItemStack> drops) {}

    /** What the block being broken on this thread gives; the game makes its drops within the same break. */
    private static final ThreadLocal<Sheared> PENDING = new ThreadLocal<>();

    private Shears1710() {}

    static void beforeBreak(BlockEvent.BreakEvent e) {
        PENDING.remove();
        if (e.isCanceled() || e.getPlayer() == null || e.getPlayer().isCreative() || !(e.getLevel() instanceof Level level) || level.isClientSide()) return;
        var held = e.getPlayer().getMainHandItem();
        if (!asks(held, e.getState()) || !(BlockBridge.legacyBlock(e.getState()) instanceof IShearable shearable)) return;
        BlockPos p = e.getPos().immutable();
        try {
            var world = World.mcc$wrap(level);
            ItemStack tool = ItemStack.mcc$wrap(held);
            if (!shearable.isShearable(tool, world, p.getX(), p.getY(), p.getZ())) return;
            var sheared = shearable.onSheared(tool, world, p.getX(), p.getY(), p.getZ(), EnchantmentHelper.getEnchantmentLevel(Enchantment.fortune.effectId, tool));
            List<net.minecraft.world.item.ItemStack> drops = new ArrayList<>();
            if (sheared != null) {
                for (ItemStack s : sheared) {
                    var modern = s == null ? net.minecraft.world.item.ItemStack.EMPTY : s.mcc$modern();
                    if (!modern.isEmpty()) drops.add(modern);
                }
            }
            PENDING.set(new Sheared(level, p, e.getState(), drops));
        } catch (RuntimeException | LinkageError ex) {
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/Shears").warn("Shearing {} failed: {}", e.getState(), ex.toString());
        }
    }

    static void addDrops(BlockDropsEvent e) {
        Sheared s = PENDING.get();
        if (s == null || s.level != e.getLevel() || !s.pos.equals(e.getPos()) || s.state.getBlock() != e.getState().getBlock()) return;
        PENDING.remove();
        for (var stack : s.drops) e.getDrops().add(new ItemEntity(s.level, s.pos.getX() + 0.5D, s.pos.getY() + 0.5D, s.pos.getZ() + 0.5D, stack));
    }

    /** Whether the tool is shears; a block of the game is left to its loot table when that knows the tool as shears. */
    static boolean asks(net.minecraft.world.item.ItemStack tool, BlockState state) {
        return isShears(tool) && (state.getBlock() instanceof LegacyBlockAdapter || !tool.canPerformAction(ItemAbilities.SHEARS_DIG));
    }

    /** Vanilla shears, or a legacy item that is (extends) the shim's ItemShears or declares the "shears" tool class. */
    private static boolean isShears(net.minecraft.world.item.ItemStack stack) {
        var item = stack.getItem();
        if (item instanceof net.minecraft.world.item.ShearsItem) return true;
        if (!(item instanceof LegacyItemHolder h) || !(h.legacyItem() instanceof legacyconnector.v1_7_10.net.minecraft.item.Item legacy)) return false;
        if (legacy instanceof legacyconnector.v1_7_10.net.minecraft.item.ItemShears) return true;
        try {
            var classes = legacy.getToolClasses(ItemStack.mcc$wrap(stack));
            return classes != null && classes.contains("shears");
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }
}
