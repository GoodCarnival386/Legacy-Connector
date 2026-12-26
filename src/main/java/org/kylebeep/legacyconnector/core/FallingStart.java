package org.kylebeep.legacyconnector.core;

import net.minecraft.world.entity.item.FallingBlockEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyBlockAdapter;

/**
 * How a falling block began up to 1.12.2 ({@code BlockFalling.checkFallable}, {@code EntityFallingBlock.onUpdate}): the entity was put into the world while
 * its block still stood there. Its first tick took the block away, or, when another block stood there by then, ended the entity. The modern
 * {@code FallingBlockEntity.fall} takes the block at once, so a block that did something else with its place right after ({@code super.updateTick}, then its own
 * code: the markers of generated structures do) fell all the same and started again where it landed.
 */
public final class FallingStart {
    /** In the entity's own data, so an entity saved before its first tick still has it to do. */
    private static final String KEY = "legacyconnector:takes_block";

    private FallingStart() {}

    public static void register(IEventBus game) {
        game.addListener(FallingStart::onTick);
    }

    /** The entity has yet to take its block out of the world. */
    public static void takesItsBlock(FallingBlockEntity entity) {
        entity.getPersistentData().putBoolean(KEY, true);
    }

    private static void onTick(EntityTickEvent.Pre e) {
        if (e.getEntity() instanceof FallingBlockEntity falling && !falling.level().isClientSide() && !firstTick(falling)) e.setCanceled(true);
    }

    /** Before a tick: takes the block on the first one; false when the entity ended because its block was no longer there. */
    static boolean firstTick(FallingBlockEntity entity) {
        // a mod that sets the time itself skips the first tick, as it did then
        if (entity.time != 0 || !entity.getPersistentData().contains(KEY)) return true;
        entity.getPersistentData().remove(KEY);
        var level = entity.level();
        var pos = entity.blockPosition();
        if (!LegacyBlockAdapter.sameFamily(level.getBlockState(pos).getBlock(), entity.getBlockState().getBlock())) {
            entity.discard();
            return false;
        }
        level.removeBlock(pos, false);
        return true;
    }
}
