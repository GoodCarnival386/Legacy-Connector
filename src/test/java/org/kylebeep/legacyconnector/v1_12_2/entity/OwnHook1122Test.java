package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.entity.projectile.EntityFishHook;
import legacyconnector.v1_12_2.net.minecraft.item.ItemFishingRod;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.AServerPlayer;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122;
import testmod1122.Hooks1122;
import testmod1122.Shells1122;

/** A 1.12.2 mod's own fishing hook flies, floats, takes hold and is reeled in, as EntityFishHook did. */
class OwnHook1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static BlocksLevel level(Map<BlockPos, BlockState> blocks) throws ReflectiveOperationException {
        return BlocksLevel.of(blocks).withWorldData().withServer().withDamage();
    }

    private static Hooks1122.Angler angler(BlocksLevel level) throws ReflectiveOperationException {
        var player = AServerPlayer.of(level, GameType.SURVIVAL);
        player.setPos(0.5, 64, 0.5);
        player.setYRot(0);
        player.setXRot(0);
        return new Hooks1122.Angler(player).with(new ItemFishingRod());
    }

    @Test
    void itIsThrownAlongTheLookAndPullsWhatItHits() throws Exception {
        var level = level(new HashMap<>());
        var angler = angler(level);
        var target = HostedMob1122.in(Shells1122.Shulker.class, level);
        target.mcc$entity.setPos(0.5, 65, 5.5);
        var hook = HostedMob1122.thing(Hooks1122.Hook.class, level).by(angler);
        assertSame(hook, EntityPlayer.mcc$get$fishEntity(angler));
        assertEquals(0.5, hook.mcc$x(), 1.0E-3);
        assertEquals(65.62, hook.mcc$y(), 1.0E-3);
        assertEquals(0.8, hook.mcc$z(), 1.0E-3);
        assertEquals(1.1, Entity.mcc$get$motionZ(hook), 0.05);
        assertEquals(0, Entity.mcc$get$motionY(hook), 1.0E-3);

        for (int i = 0; i < 10 && EntityFishHook.mcc$get$caughtEntity(hook) == null; ++i) hook.onUpdate();
        assertSame(target, EntityFishHook.mcc$get$caughtEntity(hook));
        assertEquals(target.getEntityId() + 1, hook.getDataManager().get(EntityFishHook.DATA_HOOKED_ENTITY));
        hook.onUpdate();
        hook.onUpdate();
        assertSame(EntityFishHook.State.HOOKED_IN_ENTITY, EntityFishHook.mcc$get$currentState(hook));
        assertEquals(5.5, hook.mcc$z(), 1.0E-6);

        double before = Entity.mcc$get$motionZ(target);
        assertEquals(5, hook.handleHookRetraction());
        assertEquals(before - 0.5, Entity.mcc$get$motionZ(target), 1.0E-6);
        assertNull(EntityPlayer.mcc$get$fishEntity(angler));
        assertTrue(Entity.mcc$get$isDead(hook));
    }

    @Test
    void itLiesOnTheGroundAndGoesWithoutARod() throws Exception {
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        for (int x = -2; x <= 2; ++x) for (int z = 0; z <= 12; ++z) blocks.put(new BlockPos(x, 63, z), Blocks.STONE.defaultBlockState());
        var level = level(blocks);
        var angler = angler(level);
        var hook = HostedMob1122.thing(Hooks1122.Hook.class, level).by(angler);
        for (int i = 0; i < 60; ++i) hook.onUpdate();
        assertEquals(64, hook.mcc$y(), 0.3);
        assertTrue(EntityFishHook.mcc$get$inGround(hook));
        assertEquals(2, hook.handleHookRetraction());

        var second = HostedMob1122.thing(Hooks1122.Hook.class, level).by(angler);
        angler.held = legacyconnector.v1_12_2.net.minecraft.item.ItemStack.EMPTY;
        second.onUpdate();
        assertTrue(Entity.mcc$get$isDead(second));
    }

    @Test
    void itFloatsOnWater() throws Exception {
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        for (int x = -2; x <= 2; ++x) for (int z = 0; z <= 14; ++z) for (int y = 60; y <= 63; ++y) blocks.put(new BlockPos(x, y, z), Blocks.WATER.defaultBlockState());
        var level = level(blocks);
        var hook = HostedMob1122.thing(Hooks1122.Hook.class, level).by(angler(level));
        for (int i = 0; i < 80; ++i) hook.onUpdate();
        assertSame(EntityFishHook.State.BOBBING, EntityFishHook.mcc$get$currentState(hook));
        assertEquals(63.8, hook.mcc$y(), 0.35);
        assertSame(FishingHook.class, hook.mcc$forLoot().getClass());
    }

    @Test
    void theGamesHookTakesLuckAndLure() throws Exception {
        var modern = new FishingHook(EntityType.FISHING_BOBBER, level(new HashMap<>()));
        var hook = (EntityFishHook) EntityBridge1122.wrap(modern);
        hook.setLuck(2);
        hook.setLureSpeed(3);
        assertEquals(2, number(modern, "luck"));
        assertEquals(300, number(modern, "lureSpeed"));
    }

    private static int number(FishingHook hook, String field) throws ReflectiveOperationException {
        var f = FishingHook.class.getDeclaredField(field);
        f.setAccessible(true);
        return f.getInt(hook);
    }
}
