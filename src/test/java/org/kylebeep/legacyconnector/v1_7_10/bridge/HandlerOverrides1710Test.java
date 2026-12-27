package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.network.NetHandlerPlayServer;
import legacyconnector.v1_7_10.net.minecraft.network.play.client.C03PacketPlayer;
import legacyconnector.v1_7_10.net.minecraft.network.play.client.C07PacketPlayerDigging;
import legacyconnector.v1_7_10.net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import legacyconnector.v1_7_10.net.minecraft.network.play.client.C0BPacketEntityAction;
import legacyconnector.v1_7_10.net.minecraft.network.play.client.C0CPacketInput;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_6_4.bridge.HandlerOverrides164;

/** A 1.7.10 mod's own connection handler gets the packets whose methods it overrides, and its super call is the host's handling. */
class HandlerOverrides1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static class Reaching extends NetHandlerPlayServer {
        final List<String> log = new ArrayList<>();

        Reaching() {
            super(null, null, null);
        }

        @Override
        public void processPlayerDigging(C07PacketPlayerDigging packet) {
            log.add("reach");
            super.processPlayerDigging(packet);
        }

        @Override
        public void processInput(C0CPacketInput packet) {
            log.add("ignored " + packet.getForwardSpeed());
        }
    }

    private static ServerboundPlayerActionPacket dig(ServerboundPlayerActionPacket.Action action) {
        return new ServerboundPlayerActionPacket(action, new BlockPos(3, 64, -7), Direction.EAST);
    }

    @Test
    void theOverrideRunsAroundTheHost() {
        var h = new Reaching();
        assertTrue(HandlerOverrides1710.take(null, h, dig(ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK), () -> {
            assertTrue(HandlerOverrides164.reentering());
            h.log.add("host");
        }));
        assertEquals(List.of("reach", "host"), h.log);
        assertFalse(HandlerOverrides164.reentering());
    }

    @Test
    void withoutASuperCallTheHostDoesNothing() {
        var h = new Reaching();
        assertTrue(HandlerOverrides1710.take(null, h, new ServerboundPlayerInputPacket(0F, 1F, false, false), () -> h.log.add("host")));
        assertEquals(List.of("ignored 1.0"), h.log);
    }

    @Test
    void whatIsNotOverriddenStaysWithTheHost() {
        var h = new Reaching();
        assertFalse(HandlerOverrides1710.take(null, h, new ServerboundMovePlayerPacket.StatusOnly(true), () -> h.log.add("host")));
        assertFalse(HandlerOverrides1710.take(null, h, new ServerboundSwingPacket(InteractionHand.MAIN_HAND), () -> h.log.add("host")));
        assertFalse(HandlerOverrides1710.take(null, h, dig(ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND), () -> h.log.add("host")), "1.7.10 had no off hand");
        assertTrue(h.log.isEmpty());
        assertTrue(HandlerOverrides1710.overridesAny(Reaching.class));
        assertFalse(HandlerOverrides1710.overridesAny(NetHandlerPlayServer.class), "the shim declares them itself");
    }

    @Test
    void thePacketsAreThoseOfA1710Client() {
        var h = new Reaching();
        var move = (C03PacketPlayer) HandlerOverrides1710.legacyOf(null, h, new ServerboundMovePlayerPacket.PosRot(1, 65, 2, 90F, 10F, true));
        assertEquals(List.of(1D, 65D, 2D, 65D + 1.62D), List.of(move.getPositionX(), move.getPositionY(), move.getPositionZ(), move.getStance()));
        assertTrue(move.func_149466_j() && move.getRotating() && move.func_149465_i());
        var look = (C03PacketPlayer) HandlerOverrides1710.legacyOf(null, h, new ServerboundMovePlayerPacket.Rot(90F, 10F, false));
        assertTrue(!look.func_149466_j() && look.getRotating());
        assertEquals(90F, look.getYaw());
        var use = (C08PacketPlayerBlockPlacement) HandlerOverrides1710.legacyOf(null, h, new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, 1, 0F, 0F));
        assertEquals(List.of(-1, -1, -1, 255), List.of(use.getPlacedBlockX(), use.getPlacedBlockY(), use.getPlacedBlockZ(), use.getPlacedBlockDirection()));
        assertNull(HandlerOverrides1710.legacyOf(null, h, new ServerboundUseItemPacket(InteractionHand.OFF_HAND, 1, 0F, 0F)));
        var place = (C08PacketPlayerBlockPlacement) HandlerOverrides1710.legacyOf(null, h, new ServerboundUseItemOnPacket(InteractionHand.MAIN_HAND,
                new BlockHitResult(new Vec3(3.5, 65, -6.75), Direction.UP, new BlockPos(3, 64, -7), false), 1));
        assertEquals(List.of(3, 64, -7, 1), List.of(place.getPlacedBlockX(), place.getPlacedBlockY(), place.getPlacedBlockZ(), place.getPlacedBlockDirection()));
        assertEquals(List.of(0.5F, 1F, 0.25F), List.of(place.getPlacedBlockOffsetX(), place.getPlacedBlockOffsetY(), place.getPlacedBlockOffsetZ()));
        var release = (C07PacketPlayerDigging) HandlerOverrides1710.legacyOf(null, h, dig(ServerboundPlayerActionPacket.Action.RELEASE_USE_ITEM));
        assertEquals(List.of(5, 0, 0, 0, 255), List.of(release.getDiggedBlockStatus(), release.getDiggedBlockX(), release.getDiggedBlockY(),
                release.getDiggedBlockZ(), release.getDiggingBlockFace()));
    }

    @Test
    void aHorseJumpIsSixAndItsInventorySeven() {
        var jump = new C0BPacketEntityAction(null, 6, 80);
        assertEquals(80, jump.func_149512_e());
        assertEquals(ServerboundPlayerCommandPacket.Action.START_RIDING_JUMP, jump.mcc$modernAction());
        assertEquals(ServerboundPlayerCommandPacket.Action.OPEN_INVENTORY, new C0BPacketEntityAction(null, 7).mcc$modernAction());
        assertNull(new C0BPacketEntityAction(null, 8).mcc$modernAction());
    }
}
