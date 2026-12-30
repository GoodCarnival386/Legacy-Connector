package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.event.entity.item.ItemExpireEvent;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122Item;
import testmod1122.LostDefaults1122;

/** 1.12.2 mods hear a dropped item's end, and keep it if they cancel, as Forge's EntityItem.onUpdate asked them. */
class ItemExpire1122Test {
    private static final net.minecraft.core.BlockPos AT = new net.minecraft.core.BlockPos(3, 70, -5);

    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
        GameForTests.entities();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    /** What the test's mod does when it hears of a dying item. */
    public static final class Watcher {
        final List<Integer> offered = new ArrayList<>();
        Consumer<ItemExpireEvent> then = e -> {};

        @SubscribeEvent
        public void onExpire(ItemExpireEvent event) {
            offered.add(event.getExtraLife());
            then.accept(event);
        }
    }

    private final Watcher watcher = new Watcher();
    private final IEventBus bridge = BusBuilder.builder().build();
    private final Consumer<net.neoforged.neoforge.event.entity.item.ItemExpireEvent> game = bridge::post;
    private boolean wasShutDown;

    private static java.lang.reflect.Field shutdown() throws ReflectiveOperationException {
        var f = NeoForge.EVENT_BUS.getClass().getDeclaredField("shutdown");
        f.setAccessible(true);
        return f;
    }

    /** The bridge's listeners on a bus of the test's own, fed with what the game posts. */
    @BeforeEach
    void listen() throws ReflectiveOperationException {
        var register = EventBridge1122.class.getDeclaredMethod("registerAreaF", IEventBus.class);
        register.setAccessible(true);
        register.invoke(null, bridge);
        wasShutDown = shutdown().getBoolean(NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.start();
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.entity.item.ItemExpireEvent.class, game);
        MinecraftForge.EVENT_BUS.register(watcher);
    }

    @AfterEach
    void stop() throws ReflectiveOperationException {
        MinecraftForge.EVENT_BUS.unregister(watcher);
        NeoForge.EVENT_BUS.unregister(game);
        shutdown().setBoolean(NeoForge.EVENT_BUS, wasShutDown);
    }

    private static BlocksLevel pool() throws ReflectiveOperationException {
        return BlocksLevel.of(Map.of(AT, net.minecraft.world.level.block.Blocks.WATER.defaultBlockState())).withServer().writable().withWorldData().withDamage();
    }

    /** One tick short of its end. */
    private static ItemEntity dying(BlocksLevel level, ItemStack stack) {
        var item = new ItemEntity(level, AT.getX() + 0.5, AT.getY() + 0.5, AT.getZ() + 0.5, stack);
        item.setNoGravity(true);
        item.setDeltaMovement(0, 0, 0);
        item.lifespan = 200;
        ageTo(item, 199);
        level.added.add(item);
        return item;
    }

    private static void ageTo(ItemEntity item, int age) {
        org.kylebeep.legacyconnector.v1_12_2.entity.ItemEntityAccess1122.setAge(item, age);
    }

    private static ItemStack stick() {
        return new ItemStack(Items.STICK);
    }

    @Test
    void theItemThatDiesInWaterTurnsIt() throws ReflectiveOperationException {
        var level = pool();
        watcher.then = event -> {
            var item = event.getEntityItem();
            var at = new BlockPos(item);
            var world = item.getEntityWorld();
            if (world.getBlockState(at).getBlock() == Blocks.WATER) world.setBlockState(at, Blocks.STONE.getDefaultState());
        };
        var item = dying(level, stick());
        item.tick();
        assertEquals(1, watcher.offered.size(), "the mod hears of it");
        assertEquals(net.minecraft.world.level.block.Blocks.STONE, level.getBlockState(AT).getBlock());
        assertTrue(item.isRemoved(), "not cancelled: the item is gone");
    }

    @Test
    void cancellingKeepsItForTheTimeGiven() throws ReflectiveOperationException {
        watcher.then = event -> {
            event.setCanceled(true);
            event.setExtraLife(100);
        };
        var item = dying(pool(), stick());
        item.tick();
        assertFalse(item.isRemoved());
        assertEquals(300, item.lifespan);
    }

    @Test
    void theTimeOfferedIsTheItemsOwnLifespan() throws ReflectiveOperationException {
        var registry = org.kylebeep.legacyconnector.util.OpenItemRegistry.open();
        Legacy1122Item lasting;
        try {
            lasting = new Legacy1122Item(new LostDefaults1122.Lasting(), 0, new net.minecraft.world.item.Item.Properties());
        } finally {
            registry.restore();
        }
        watcher.then = event -> event.setCanceled(true); // and leaves the offer as it is
        var item = dying(pool(), new ItemStack(Holder.direct((net.minecraft.world.item.Item) lasting)));
        item.tick();
        assertEquals(List.of(6200), watcher.offered);
        assertFalse(item.isRemoved());
        assertEquals(6400, item.lifespan);
    }

    @Test
    void cancellingWithNoTimeKeepsItAndAsksAgain() throws ReflectiveOperationException {
        watcher.then = event -> {
            event.setCanceled(true);
            event.setExtraLife(0);
        };
        var item = dying(pool(), stick());
        for (int tick = 0; tick < 3; tick++) item.tick();
        assertFalse(item.isRemoved());
        assertEquals(3, watcher.offered.size());
    }

    @Test
    void cancellingWithANegativeTimeLetsItGo() throws ReflectiveOperationException {
        watcher.then = event -> {
            event.setCanceled(true);
            event.setExtraLife(-1);
        };
        var item = dying(pool(), stick());
        item.tick();
        assertEquals(1, watcher.offered.size());
        assertTrue(item.isRemoved());
    }

    @Test
    void timeWithoutCancellingCountsForNothing() throws ReflectiveOperationException {
        watcher.then = event -> event.setExtraLife(100);
        var item = dying(pool(), stick());
        item.tick();
        assertEquals(1, watcher.offered.size());
        assertTrue(item.isRemoved());
    }

    @Test
    void theLargestTimeKeepsIt() throws ReflectiveOperationException {
        watcher.then = event -> {
            event.setCanceled(true);
            event.setExtraLife(Integer.MAX_VALUE);
        };
        var item = dying(pool(), stick());
        item.tick();
        assertFalse(item.isRemoved(), "no overflow");
    }

    @Test
    void nothingIsAskedAboutAnEmptyStack() throws ReflectiveOperationException {
        var item = dying(pool(), stick());
        item.setItem(ItemStack.EMPTY);
        EventHooks.onItemExpire(item);
        assertEquals(0, watcher.offered.size());
    }

    /** A mod's own item entity asks through Forge's hook, which also posts NeoForge's: the mods hear of it once. */
    @Test
    void aModsOwnItemEntityIsAskedOnce() throws ReflectiveOperationException {
        var legacy = new testmod1122.OwnItem1122(new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.STICK));
        @SuppressWarnings({"unchecked", "rawtypes"})
        var host = new org.kylebeep.legacyconnector.v1_12_2.entity.ItemHost1122((net.minecraft.world.entity.EntityType) net.minecraft.world.entity.EntityType.ITEM, pool(), legacy);
        legacy.mcc$markHosted();
        legacyconnector.v1_12_2.net.minecraftforge.event.ForgeEventFactory.onItemExpire(legacy, legacy.getItem());
        assertEquals(1, watcher.offered.size());
    }
}
