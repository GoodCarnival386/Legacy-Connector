package org.kylebeep.legacyconnector.core;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.LiquidBlock;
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

    /** As {@link #KEY}, but the block is out of the world already. */
    private static final String LEFT = "legacyconnector:left_block";
    /** The entity comes down where the middle of its box is, as in 1.7.10. */
    private static final String MIDDLE = "legacyconnector:lands_by_middle";
    /** Half the height of the box, 1.7.10's yOffset. */
    private static final double HALF = 0.98F / 2.0F;

    private FallingStart() {}

    public static void register(IEventBus game) {
        game.addListener(FallingStart::onTick);
    }

    /** The entity has yet to take its block out of the world. */
    public static void takesItsBlock(FallingBlockEntity entity) {
        entity.getPersistentData().putBoolean(KEY, true);
    }

    /**
     * The entity's block is out of the world already (1.12.2's {@code BlockFalling}, which itself ends the entity when its place is written to in the same
     * update tick): the first tick has only to see whether another block was put there since.
     */
    public static void leftItsBlock(FallingBlockEntity entity) {
        entity.getPersistentData().putBoolean(LEFT, true);
    }

    /**
     * 1.7.10's entity had its position in the middle of its box, and its {@code onUpdate} set the block down at the floor of that; later versions take the
     * bottom. On a block that is over half but not wholly high (soul sand, a mod's sand 7/8 high) the bottom is still in that block's place, and what
     * fell became an item; the middle is in the place above.
     */
    public static void landsByItsMiddle(FallingBlockEntity entity) {
        entity.getPersistentData().putBoolean(MIDDLE, true);
    }

    /** Where the entity is for its own tick, {@code own} for one that is not of 1.7.10. */
    public static BlockPos place(FallingBlockEntity entity, BlockPos own) {
        return entity.getPersistentData().contains(MIDDLE) ? BlockPos.containing(entity.getX(), entity.getY() + HALF, entity.getZ()) : own;
    }

    private static void onTick(EntityTickEvent.Pre e) {
        if (e.getEntity() instanceof FallingBlockEntity falling && !falling.level().isClientSide() && !firstTick(falling)) e.setCanceled(true);
    }

    /** Before a tick: takes the block on the first one; false when the entity ended because its block was no longer there. */
    static boolean firstTick(FallingBlockEntity entity) {
        // a mod that sets the time itself skips the first tick, as it did then
        var data = entity.getPersistentData();
        boolean left = data.contains(LEFT);
        if (entity.time != 0 || !left && !data.contains(KEY)) return true;
        data.remove(KEY);
        data.remove(LEFT);
        var level = entity.level();
        var pos = place(entity, entity.blockPosition());
        // a liquid may have run into the place the block left; while the block stood it could not
        if (left && (level.getBlockState(pos).isAir() || level.getBlockState(pos).getBlock() instanceof LiquidBlock)) return true;
        if (!LegacyBlockAdapter.sameFamily(level.getBlockState(pos).getBlock(), entity.getBlockState().getBlock())) {
            entity.discard();
            return false;
        }
        level.removeBlock(pos, false);
        return true;
    }
}
