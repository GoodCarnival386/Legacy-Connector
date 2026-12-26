package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.AServerPlayer;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.BreakExperience;
import org.kylebeep.legacyconnector.core.data.TestComponents;
import org.kylebeep.legacyconnector.util.OpenItemRegistry;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122Item;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122PlainBlock;
import testmod1122.Hedge1122;

/** A player breaks a block: the held item comes before the block is shorn for it, and the break event knows the block's experience. */
class Breaks1122Test {
    private static final BlockPos AT = new BlockPos(3, 70, -5);
    private static final List<String> ASKED = new ArrayList<>();
    private static OpenItemRegistry items;
    private static Hedge1122.Shears shears;
    private static Legacy1122Item modern;
    private static Hedge1122 hedge;
    private static BlockState state;

    @BeforeAll
    static void open() throws Exception {
        GameForTests.boot();
        GameForTests.living();
        TestComponents.bindLegacyMeta();
        TestComponents.bindForgeCaps1122();
        if (BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
        items = OpenItemRegistry.open();
        shears = new Hedge1122.Shears(ASKED);
        modern = new Legacy1122Item(shears, 0, new net.minecraft.world.item.Item.Properties()); // not registered: Numbers1122Test asks every registered item for its number
        variants().put(shears, Map.of(0, modern));
        hedge = new Hedge1122(ASKED);
        var block = new Legacy1122PlainBlock(hedge, BlockBehaviour.Properties.of());
        hedge.mcc$modern = block;
        state = block.defaultBlockState();
    }

    @SuppressWarnings("unchecked")
    private static Map<Item, Map<Integer, net.minecraft.world.item.Item>> variants() throws Exception {
        var field = ItemBridge1122.class.getDeclaredField("VARIANTS");
        field.setAccessible(true);
        return (Map<Item, Map<Integer, net.minecraft.world.item.Item>>) field.get(null);
    }

    @AfterAll
    static void close() throws Exception {
        if (items != null) items.restore();
        if (shears != null) variants().remove(shears);
    }

    @BeforeEach
    void nothingAsked() {
        ASKED.clear();
    }

    private static boolean broken() throws Exception {
        var level = BlocksLevel.of(Map.of(AT, state)).withServer();
        var player = AServerPlayer.of(level, GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(modern));
        var bus = BusBuilder.builder().build();
        Breaks1122.register(bus);
        return bus.post(new BlockEvent.BreakEvent(level, AT, state, player)).isCanceled();
    }

    @Test
    void aModsShearsDoTheirOwnWork() throws Exception {
        shears.done = true;
        assertTrue(broken());
        assertEquals(List.of("shears"), ASKED);
    }

    @Test
    void shearsThatDoNotCallTheGamesTakeNothingMore() throws Exception {
        shears.done = false;
        assertFalse(broken());
        assertEquals(List.of("shears"), ASKED);
    }

    private static final class Miner extends EntityPlayer {
        Miner() {
            super(null, null);
        }

        @Override
        public legacyconnector.v1_12_2.net.minecraft.item.ItemStack getHeldItemMainhand() {
            return legacyconnector.v1_12_2.net.minecraft.item.ItemStack.EMPTY;
        }
    }

    @Test
    void theBreakEventKnowsTheExperience() throws Exception {
        var world = WorldBridge1122.wrap(BlocksLevel.of(Map.of(AT, state)).withServer());
        var pos = legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos.mcc$of(AT);
        var event = new legacyconnector.v1_12_2.net.minecraftforge.event.world.BlockEvent.BreakEvent(world, pos, hedge.getDefaultState(), Allocated.of(Miner.class));
        assertEquals(9, event.getExpToDrop());
        assertFalse(event.mcc$expSet());
        event.setExpToDrop(20);
        assertTrue(event.mcc$expSet());
        event.setCanceled(true);
        assertEquals(0, event.getExpToDrop());
    }

    @Test
    void whatAHandlerSetIsForThatBlockAndOnce() throws Exception {
        var level = BlocksLevel.of(Map.of(AT, state)).withServer();
        BreakExperience.set(level, AT, 20, null);
        assertNull(BreakExperience.take(level, AT.above()));
        assertEquals(20, BreakExperience.take(level, AT));
        assertNull(BreakExperience.take(level, AT));
    }

    /** Tools drop the event's experience themselves after harvestBlock, which gave none in 1.12.2. */
    @Test
    void aHarvestByLegacyCodeGivesNone() throws Exception {
        var drops = Allocated.of(BlockDropsEvent.class);
        drops.setDroppedExperience(5);
        BreakExperience.without(() -> BreakExperience.onDrops(drops));
        assertEquals(0, drops.getDroppedExperience());
    }

    /** World.destroyBlock dropped the items alone, of every block: the caller has the experience from the break event. */
    @Test
    void aBlockLegacyCodeDestroysGivesNone() throws Exception {
        var paid = new ArrayList<Integer>();
        var level = (net.minecraft.world.level.LevelAccessor) java.lang.reflect.Proxy.newProxyInstance(Breaks1122Test.class.getClassLoader(),
                new Class<?>[] {net.minecraft.world.level.LevelAccessor.class}, (p, m, a) -> {
                    if (!m.getName().equals("destroyBlock")) throw new AssertionError(m);
                    var drops = Allocated.of(BlockDropsEvent.class);
                    drops.setDroppedExperience(5);
                    if ((Boolean) a[1]) BreakExperience.onDrops(drops);
                    paid.add(drops.getDroppedExperience());
                    return true;
                });
        assertTrue(BreakExperience.destroyWithout(level, AT, true));
        assertEquals(List.of(0), paid);
        assertTrue(BreakExperience.destroyWithout(level, AT, false));
        assertEquals(List.of(0, 5), paid, "nothing drops, nothing is asked");
    }

    private static final class Rich extends net.minecraft.world.level.block.Block {
        final List<Integer> popped = new ArrayList<>();

        Rich() {
            super(BlockBehaviour.Properties.of());
        }

        @Override
        public void popExperience(net.minecraft.server.level.ServerLevel level, BlockPos pos, int amount) {
            popped.add(amount);
        }
    }

    private static List<Integer> after(boolean goes, boolean drops) throws Exception {
        var rich = new Rich();
        var level = BlocksLevel.of(Map.of(AT, rich.defaultBlockState())).withServer();
        // two handlers, or one that sets it twice: the last value counts, and is given once
        BreakExperience.set(level, AT, 7, AServerPlayer.of(level, GameType.SURVIVAL));
        BreakExperience.set(level, AT, 20, AServerPlayer.of(level, GameType.SURVIVAL));
        if (drops) BreakExperience.take(level, AT);
        var gone = BlocksLevel.class.getDeclaredField("blocks");
        gone.setAccessible(true);
        if (goes) ((Map<?, ?>) gone.get(level)).remove(AT);
        var tasks = net.minecraft.util.thread.BlockableEventLoop.class.getDeclaredField("pendingRunnables");
        tasks.setAccessible(true);
        for (Object task; (task = ((java.util.Queue<?>) tasks.get(level.getServer())).poll()) != null;) ((Runnable) task).run();
        return rich.popped;
    }

    /** tryHarvestBlock dropped the event's experience whenever the block went, also for a tool that does not harvest it. */
    @Test
    void aBlockThatDropsNothingStillGivesTheEventsExperience() throws Exception {
        assertEquals(List.of(20), after(true, false));
        assertEquals(List.of(), after(false, false), "the block was kept");
        assertEquals(List.of(), after(true, true), "it came with the drops");
    }
}
