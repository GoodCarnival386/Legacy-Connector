package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.AServerPlayer;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.12.2 had one egg item: Items.SPAWN_EGG.onItemUse spawns what the stack in the hand names (read from ItemMonsterPlacer). */
class HeldEgg1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static final class Hand extends EntityPlayer {
        Hand(Player modern) {
            super(modern);
        }

        @Override
        public boolean isAllowEdit() {
            return true;
        }

        @Override
        public boolean isSpectator() {
            return false;
        }

        @Override
        public boolean isCreative() {
            return false;
        }
    }

    @Test
    void theHeldEggSaysWhatComesOut() throws Exception {
        var at = new net.minecraft.core.BlockPos(3, 70, -5);
        var level = BlocksLevel.of(Map.of(at, Blocks.STONE.defaultBlockState())).withServer().withWorldData().writable();
        var modern = AServerPlayer.source(level);
        modern.setItemInHand(InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COW_SPAWN_EGG, 2));
        // on a thread of the server, as in the game: the stacks handed out are written back by side
        var use = new java.util.concurrent.FutureTask<>(() -> {
            var used = Items.SPAWN_EGG.onItemUse(new Hand(modern), WorldBridge1122.wrap(level), BlockPos.mcc$of(at), EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 1.0F, 0.5F);
            org.kylebeep.legacyconnector.v1_12_2.entity.LiveStacks1122.flushAll();
            return used;
        });
        net.neoforged.fml.util.thread.SidedThreadGroups.SERVER.newThread(use).start();
        assertEquals(EnumActionResult.SUCCESS, use.get());
        assertEquals(1, level.added.size());
        assertSame(EntityType.COW, level.added.get(0).getType());
        assertEquals(new net.minecraft.core.BlockPos(3, 71, -5), level.added.get(0).blockPosition());
        assertEquals(1, modern.getMainHandItem().getCount(), "one egg used");
    }
}
