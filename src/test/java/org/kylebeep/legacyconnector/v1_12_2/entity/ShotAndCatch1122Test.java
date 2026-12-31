package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.event.ForgeEventFactory;
import legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.ArrowLooseEvent;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.AServerPlayer;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameEvents;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122;

/** ForgeEventFactory.onArrowLoose hands the event the very stack it was given. */
class ShotAndCatch1122Test {
    public static final class Hears {
        final List<ItemStack> bows = new ArrayList<>();

        @SubscribeEvent
        public void shot(ArrowLooseEvent event) {
            bows.add(event.getBow());
            event.setCharge(event.getCharge() + 1);
        }
    }

    @BeforeAll
    static void boot() {
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @Test
    void theEventHasTheCallersBow() throws ReflectiveOperationException {
        var player = (EntityPlayer) EntityBridge1122.wrap(AServerPlayer.source(BlocksLevel.of(Map.of()).withServer().withWorldData()));
        var bow = new ItemStack(Items.BOW);
        var mod = new Hears();
        MinecraftForge.EVENT_BUS.register(mod);
        try (var events = new GameEvents().through(ForgeEvents1122::register, net.neoforged.neoforge.event.entity.player.ArrowLooseEvent.class)) {
            assertEquals(8, ForgeEventFactory.onArrowLoose(bow, player.getEntityWorld(), player, 7, true));
        } finally {
            MinecraftForge.EVENT_BUS.unregister(mod);
        }
        assertEquals(1, mod.bows.size());
        assertSame(bow, mod.bows.get(0));
    }
}
