package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.bridge.TileViews1122;
import org.kylebeep.legacyconnector.v1_7_10.bridge.TileEntityBridge;

/**
 * Making the old view of a block entity may read it: a chest rolls its loot then and may wait for a chunk. The thread that generates the chunk asks for the
 * view of another block entity, so none may wait for the first (GregTech: New Horizons' server stood still when a chunk with a chest was unloaded).
 */
class ViewsMadeUnlockedTest {
    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    /** A chest that, the first time it is read, needs another thread to see the view of {@code other}. */
    private static final class Chest extends ChestBlockEntity {
        private final Function<BlockEntity, Object> view;
        private final BlockEntity other = new ChestBlockEntity(new BlockPos(16, 64, 0), Blocks.CHEST.defaultBlockState());
        private boolean read;
        private boolean answered;

        Chest(Function<BlockEntity, Object> view) {
            super(new BlockPos(0, 64, 0), Blocks.CHEST.defaultBlockState());
            this.view = view;
        }

        @Override
        public ItemStack getItem(int slot) {
            read();
            return super.getItem(slot);
        }

        void read() {
            if (read) return;
            read = true;
            try {
                answered = CompletableFuture.supplyAsync(() -> view.apply(other)).get(5, TimeUnit.SECONDS) != null;
            } catch (Exception e) {
                answered = false;
            }
        }
    }

    private static void check(Function<BlockEntity, Object> view) {
        Chest chest = new Chest(view);
        Object made = view.apply(chest);
        assertNotNull(made);
        assertTrue(chest.read, "the view did not read its chest");
        assertTrue(chest.answered, "another thread waited until the view was made");
        assertSame(made, view.apply(chest));
    }

    @Test
    void of1710() {
        check(be -> TileEntityBridge.renderViewOf(be, be.getBlockPos()));
    }

    @Test
    void of1122() {
        // the chest's view reads nothing when it is made, others do: one of those stands for them here
        TileViews1122.addFactory(be -> {
            if (be instanceof Chest chest) chest.read();
            return null;
        });
        check(be -> TileViews1122.view(null, be));
    }

    /** Making a view may ask for the same view (the loot tells the comparators beside the chest): the first one recorded stays. */
    @Test
    void theFirstRecordedStays() {
        var views = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<String, Object>());
        Object[] inner = new Object[1];
        Object outer = FirstView.of(views, "a", k -> {
            inner[0] = FirstView.of(views, "a", l -> "inner");
            return "outer";
        });
        assertEquals("inner", inner[0]);
        assertSame(inner[0], outer);
        assertSame(outer, FirstView.of(views, "a", k -> "later"));
    }
}
