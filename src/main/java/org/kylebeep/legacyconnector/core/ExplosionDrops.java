package org.kylebeep.legacyconnector.core;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The drops of a block an explosion takes. Up to 1.12 these passed Forge's HarvestDropsEvent like any other; NeoForge posts
 * BlockDropsEvent for a broken block but nothing on the explosion path, so {@code ExplosionHarvestMixin} hands the list to here.
 */
public final class ExplosionDrops {
    /** The drops as they should be; the list given when a listener changes nothing. */
    @FunctionalInterface
    public interface Listener {
        List<ItemStack> harvest(Level level, BlockPos pos, BlockState state, List<ItemStack> drops);
    }

    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    private ExplosionDrops() {}

    public static void add(Listener listener) {
        LISTENERS.add(listener);
    }

    public static List<ItemStack> through(Level level, BlockPos pos, BlockState state, List<ItemStack> drops) {
        for (Listener listener : LISTENERS) drops = listener.harvest(level, pos, state, drops);
        return drops;
    }
}
