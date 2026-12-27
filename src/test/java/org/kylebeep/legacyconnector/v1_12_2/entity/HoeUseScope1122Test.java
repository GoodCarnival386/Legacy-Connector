package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.UseHoeEvent;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.Event;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.event.level.BlockEvent.BlockToolModificationEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.AServerPlayer;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.data.TestComponents;

class HoeUseScope1122Test {
    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
        GameForTests.living();
        TestComponents.bindLegacyMeta();
    }

    public static final class Allow {
        @SubscribeEvent
        public void allow(UseHoeEvent event) {
            event.setResult(Event.Result.ALLOW);
        }
    }

    private static BlockToolModificationEvent event() throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of()).withServer().writable();
        var player = AServerPlayer.source(level);
        var hoe = new ItemStack(Items.IRON_HOE);
        // This tests dispatch only; a damageable stack would query the running game's enchantment registries.
        hoe.set(DataComponents.UNBREAKABLE, new Unbreakable(false));
        player.setItemInHand(InteractionHand.MAIN_HAND, hoe);
        var hit = new BlockHitResult(Vec3.ZERO, Direction.UP, BlockPos.ZERO, false);
        return new BlockToolModificationEvent(Blocks.DIRT.defaultBlockState(), new UseOnContext(player, InteractionHand.MAIN_HAND, hit),
                ItemAbilities.HOE_TILL, false);
    }

    @Test
    void onlyTheMatchingEventCanReportAllow() throws ReflectiveOperationException {
        var outer = event();
        var nested = new BlockToolModificationEvent(outer.getState(), outer.getContext(), ItemAbilities.HOE_TILL, false);
        var listener = new Allow();
        MinecraftForge.EVENT_BUS.register(listener);
        try {
            var bus = BusBuilder.builder().build();
            bus.addListener(BlockToolModificationEvent.class, current -> {
                ForgeEvents1122.onHoeUse(nested);
                current.setCanceled(true);
            });
            var canceled = ForgeEvents1122.hoeUse(outer, bus);
            assertTrue(nested.isCanceled(), "the inner handler did till its own block");
            assertTrue(canceled.canceled());
            assertFalse(canceled.allowed());

            var direct = BusBuilder.builder().build();
            direct.addListener(ForgeEvents1122::onHoeUse);
            var allowed = ForgeEvents1122.hoeUse(event(), direct);
            assertTrue(allowed.canceled(), "suppress the default tilling");
            assertTrue(allowed.allowed(), "the matching legacy handler reported success");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }
    }
}