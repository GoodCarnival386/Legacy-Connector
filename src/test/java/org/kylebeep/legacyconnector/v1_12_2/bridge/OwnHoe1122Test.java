package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.item.ItemHoe;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent.BlockToolModificationEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.AServerPlayer;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** The order of 1.12.2's hoe: the handlers, the clicked face, the block. */
class OwnHoe1122Test {
    private static final net.minecraft.core.BlockPos AT = new net.minecraft.core.BlockPos(3, 70, -5);
    private int asked;
    private boolean cancel, noReplacement, wasShutDown;
    private final Consumer<BlockToolModificationEvent> handler = event -> {
        asked++;
        if (cancel) event.setCanceled(true);
        if (noReplacement) event.setFinalState(null);
    };

    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static java.lang.reflect.Field shutdown() throws ReflectiveOperationException {
        var f = NeoForge.EVENT_BUS.getClass().getDeclaredField("shutdown");
        f.setAccessible(true);
        return f;
    }

    @BeforeEach
    void listen() throws ReflectiveOperationException {
        wasShutDown = shutdown().getBoolean(NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.start();
        NeoForge.EVENT_BUS.addListener(BlockToolModificationEvent.class, handler);
    }

    @AfterEach
    void stop() throws ReflectiveOperationException {
        NeoForge.EVENT_BUS.unregister(handler);
        shutdown().setBoolean(NeoForge.EVENT_BUS, wasShutDown);
    }

    private static final class Farmer extends EntityPlayer {
        Farmer(Player modern) {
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

    /** Notes what it was to set. */
    public static class Hoe extends ItemHoe {
        List<IBlockState> set;

        public Hoe() {
            super(ToolMaterial.IRON);
        }

        @Override
        public void setBlock(ItemStack stack, EntityPlayer player, World world, BlockPos pos, IBlockState state) {
            set.add(state);
        }
    }

    private static EnumActionResult use(Hoe hoe, net.minecraft.world.level.block.Block block, EnumFacing face) throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of(AT, block.defaultBlockState())).withServer().writable();
        var modern = AServerPlayer.source(level);
        modern.setItemInHand(InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(Items.IRON_HOE));
        return hoe.onItemUse(new Farmer(modern), WorldBridge1122.wrap(level), BlockPos.mcc$of(AT), EnumHand.MAIN_HAND, face, 0.5F, 0.5F, 0.5F);
    }

    private static Hoe hoe() throws ReflectiveOperationException {
        var hoe = Allocated.of(Hoe.class);
        hoe.set = new ArrayList<>();
        return hoe;
    }

    @Test
    void nothingIsTilledFromBelow() throws ReflectiveOperationException {
        var hoe = hoe();
        assertEquals(EnumActionResult.PASS, use(hoe, Blocks.DIRT, EnumFacing.DOWN));
        assertEquals(EnumActionResult.PASS, use(hoe, Blocks.ROOTED_DIRT, EnumFacing.DOWN));
        assertEquals(List.of(), hoe.set);
        assertEquals(2, asked, "the handlers are asked before the face");
        assertEquals(EnumActionResult.SUCCESS, use(hoe, Blocks.DIRT, EnumFacing.UP));
        assertEquals(EnumActionResult.SUCCESS, use(hoe, Blocks.DIRT, EnumFacing.NORTH));
        assertEquals(2, hoe.set.size());
        assertEquals(EnumActionResult.PASS, use(hoe, Blocks.STONE, EnumFacing.UP));
    }

    @Test
    void aHandlerMayLeaveNoReplacementWithoutCancelingTheInteraction() throws ReflectiveOperationException {
        noReplacement = true;
        var hoe = hoe();
        assertEquals(EnumActionResult.PASS, use(hoe, Blocks.DIRT, EnumFacing.UP));
        assertEquals(List.of(), hoe.set);
    }

    @Test
    void aHandlerThatCancelsEndsIt() throws ReflectiveOperationException {
        cancel = true;
        var hoe = hoe();
        assertEquals(EnumActionResult.FAIL, use(hoe, Blocks.DIRT, EnumFacing.UP));
        assertEquals(EnumActionResult.FAIL, use(hoe, Blocks.DIRT, EnumFacing.DOWN));
        assertEquals(List.of(), hoe.set);
    }
}
