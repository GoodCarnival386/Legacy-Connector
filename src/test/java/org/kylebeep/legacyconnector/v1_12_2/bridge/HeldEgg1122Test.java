package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;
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
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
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

    private static final net.minecraft.core.BlockPos AT = new net.minecraft.core.BlockPos(3, 70, -5);
    private BlocksLevel level;
    private Player modern;

    private EnumActionResult use() throws Exception {
        level = BlocksLevel.of(Map.of(AT, Blocks.STONE.defaultBlockState())).withServer().withWorldData().writable();
        modern = AServerPlayer.source(level);
        modern.setItemInHand(InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COW_SPAWN_EGG, 2));
        // on a thread of the server, as in the game: the stacks handed out are written back by side
        var use = new java.util.concurrent.FutureTask<>(() -> {
            var used = Items.SPAWN_EGG.onItemUse(new Hand(modern), WorldBridge1122.wrap(level), BlockPos.mcc$of(AT), EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 1.0F, 0.5F);
            org.kylebeep.legacyconnector.v1_12_2.entity.LiveStacks1122.flushAll();
            return used;
        });
        net.neoforged.fml.util.thread.SidedThreadGroups.SERVER.newThread(use).start();
        return use.get();
    }

    /** With {@code handler} on the game's bus, which other tests may find shut down. */
    private EnumActionResult use(java.util.function.Consumer<FinalizeSpawnEvent> handler) throws Exception {
        var shutdown = NeoForge.EVENT_BUS.getClass().getDeclaredField("shutdown");
        shutdown.setAccessible(true);
        boolean was = shutdown.getBoolean(NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.start();
        NeoForge.EVENT_BUS.addListener(FinalizeSpawnEvent.class, handler);
        try {
            return use();
        } finally {
            NeoForge.EVENT_BUS.unregister(handler);
            shutdown.setBoolean(NeoForge.EVENT_BUS, was);
        }
    }

    /** Forge's doSpecialSpawn, asked about the placed mob before its setup: a mod that takes over spawns nothing here, and no egg is used. */
    @Test
    void aModMayRefuseTheMob() throws Exception {
        List<net.minecraft.world.phys.Vec3> asked = new ArrayList<>();
        assertEquals(EnumActionResult.SUCCESS, use(event -> {
            asked.add(new net.minecraft.world.phys.Vec3(event.getX(), event.getY(), event.getZ()));
            assertEquals(asked.get(0), event.getEntity().position(), "it stands there already");
            assertEquals(null, event.getSpawner());
            event.setCanceled(true);
        }));
        assertEquals(List.of(new net.minecraft.world.phys.Vec3(3.5D, 71.0D, -4.5D)), asked);
        assertEquals(List.of(), level.added);
        assertEquals(2, modern.getMainHandItem().getCount(), "no egg used");
    }

    @Test
    void aModOfTodayMayRefuseItToo() throws Exception {
        assertEquals(EnumActionResult.SUCCESS, use(event -> event.setSpawnCancelled(true)));
        assertEquals(List.of(), level.added);
        assertEquals(2, modern.getMainHandItem().getCount(), "no egg used");
    }

    @Test
    void aHandlerThatOnlyLooksChangesNothing() throws Exception {
        int[] asked = {0};
        assertEquals(EnumActionResult.SUCCESS, use(event -> asked[0]++));
        assertEquals(1, asked[0]);
        assertEquals(1, level.added.size());
        assertEquals(1, modern.getMainHandItem().getCount(), "one egg used");
    }

    @Test
    void theHeldEggSaysWhatComesOut() throws Exception {
        assertEquals(EnumActionResult.SUCCESS, use());
        assertEquals(1, level.added.size());
        assertSame(EntityType.COW, level.added.get(0).getType());
        assertEquals(new net.minecraft.core.BlockPos(3, 71, -5), level.added.get(0).blockPosition());
        assertEquals(1, modern.getMainHandItem().getCount(), "one egg used");
    }
}
