package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.SharedMonsterAttributes;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.Shells1122;

/** A 1.12.2 mod's own shulker holds on to its block, opens and closes, and goes elsewhere when it loses its hold, as EntityShulker did. */
class OwnShulker1122Test {
    private static final BlockPos AT = new BlockPos(0, 64, 0);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static Shells1122.Shulker shulker(Map<net.minecraft.core.BlockPos, BlockState> blocks) throws ReflectiveOperationException {
        var level = BlocksLevel.of(blocks).withWorldData().withServer().withDamage();
        var shulker = HostedMob1122.in(Shells1122.Shulker.class, level);
        shulker.setPosition(0.5, 64, 0.5);
        shulker.setAttachmentPos(AT);
        shulker.told.clear();
        return shulker;
    }

    /** {@code EntityShulker$BodyHelper.updateRenderAngles} is empty, and {@code setPositionAndRotationDirect} only sets the steps to go to 0. */
    @Test
    void itNeitherTurnsNorGlides() throws Exception {
        var shulker = shulker(new HashMap<>());
        var host = HostedMob1122.host(shulker);
        host.yBodyRot = 180.0F;
        host.setYRot(20.0F);
        host.tickHeadTurn(90.0F, 1.0F);
        assertEquals(180.0F, host.yBodyRot);
        host.lerpTo(8, 70, 8, 90.0F, 0.0F, 3);
        assertEquals(0.5, host.lerpTargetX());
    }

    @Test
    void itsShellGrowsAwayFromTheBlockItHolds() throws Exception {
        var shulker = shulker(new HashMap<>(Map.of(new net.minecraft.core.BlockPos(0, 65, 0), Blocks.STONE.defaultBlockState())));
        double armor = shulker.getEntityAttribute(SharedMonsterAttributes.ARMOR).getAttributeValue();
        shulker.updateArmorModifier(0);
        assertEquals(armor + 20, shulker.getEntityAttribute(SharedMonsterAttributes.ARMOR).getAttributeValue());
        shulker.updateArmorModifier(100);
        assertEquals(armor, shulker.getEntityAttribute(SharedMonsterAttributes.ARMOR).getAttributeValue());
        assertEquals(java.util.List.of("sound 1.0", "sound 1.0"), shulker.told);
        assertEquals(100, shulker.getPeekTick());

        legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAITasks.mcc$get$taskEntries(shulker.tasks).clear(); // AIPeek opens it to 30 when it likes, one tick in 40
        // the stone is above it: it turns there, and the shell opens downwards, a twentieth a tick
        Entity.mcc$set$ticksExisted(shulker, 1);
        shulker.onUpdate();
        assertSame(EnumFacing.UP, shulker.getAttachmentFacing());
        assertEquals(0.05F, shulker.getClientPeekAmount(1), 1.0E-6F);
        for (int i = 0; i < 25; ++i) shulker.onUpdate();
        assertEquals(1.0F, shulker.getClientPeekAmount(1), 1.0E-6F);
        var box = shulker.getEntityBoundingBox();
        assertEquals(63, box.minY, 1.0E-6);
        assertEquals(65, box.maxY, 1.0E-6);
        assertEquals(AT, shulker.getAttachmentPos());
        assertTrue(HostedMob1122.host(shulker).canBeCollidedWith());
    }

    @Test
    void withoutAHoldItGoesToAnotherBlock() throws Exception {
        Map<net.minecraft.core.BlockPos, BlockState> blocks = new HashMap<>();
        for (int x = -8; x <= 8; ++x) for (int z = -8; z <= 8; ++z) for (int y = 56; y <= 72; y += 4) blocks.put(new net.minecraft.core.BlockPos(x, y, z), Blocks.STONE.defaultBlockState());
        var shulker = shulker(blocks);
        shulker.updateArmorModifier(30);
        boolean gone = false;
        for (int i = 0; i < 20 && !gone; ++i) gone = shulker.goElsewhere();
        assertTrue(gone);
        assertNotEquals(AT, shulker.getAttachmentPos());
        assertEquals(0, shulker.getPeekTick());
        var held = shulker.getAttachmentPos().offset(shulker.getAttachmentFacing());
        assertTrue(blocks.containsKey(held.mcc$modern()));
        assertFalse(blocks.containsKey(shulker.getAttachmentPos().mcc$modern()));
    }
}
