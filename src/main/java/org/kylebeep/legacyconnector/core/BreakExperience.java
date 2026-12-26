package org.kylebeep.legacyconnector.core;

import com.google.common.collect.MapMaker;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/**
 * Forge's BreakEvent carried the experience of the broken block, and a handler could change it. NeoForge's BreakEvent has none: the
 * experience is worked out here for the legacy event, and what a handler set instead is put on the block's drops a moment later.
 */
public final class BreakExperience {
    private record Change(BlockPos pos, long time, int experience) {}

    private static final Map<Object, Change> CHANGED = new MapMaker().weakKeys().makeMap();
    private static boolean listening;

    private BreakExperience() {}

    /** The experience the block would drop for this player: nothing when the player cannot harvest it (silk touch already answers 0). */
    public static int of(Player player, Level level, BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        if (player == null || !EventHooks.doPlayerHarvestCheck(player, state, level, pos)) return 0;
        return state.getExpDrop(level, pos, level.getBlockEntity(pos), player, player.getMainHandItem());
    }

    /** A handler left {@code experience} on the event for the block at {@code pos}, which is about to be broken. */
    public static synchronized void changed(Level level, BlockPos pos, int experience) {
        if (!listening) {
            listening = true;
            NeoForge.EVENT_BUS.addListener((BlockDropsEvent e) -> {
                Integer set = take(e.getLevel(), e.getPos(), e.getLevel().getGameTime());
                if (set != null) e.setDroppedExperience(set);
            });
        }
        note(level, pos, level.getGameTime(), experience);
    }

    static void note(Object key, BlockPos pos, long time, int experience) {
        CHANGED.put(key, new Change(pos.immutable(), time, Math.max(0, experience)));
    }

    /** What was noted for this block in this tick, once. A break that dropped nothing leaves a note that no later tick takes. */
    static Integer take(Object key, BlockPos pos, long time) {
        Change change = CHANGED.get(key);
        if (change == null || change.time != time || !change.pos.equals(pos)) return null;
        CHANGED.remove(key);
        return change.experience;
    }
}
