package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntitySquid;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityChest;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.village.Village;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.Chunk;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.Capability;
import legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.CapabilityDispatcher;
import legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.ICapabilityProvider;
import legacyconnector.v1_12_2.net.minecraftforge.event.AttachCapabilitiesEvent;
import legacyconnector.v1_12_2.net.minecraftforge.event.ForgeEventFactory;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.neoforged.fml.loading.FMLPaths;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** What the game's own "gather capabilities" calls hand back to a mod that asks for them itself. */
class AttachCapabilities1122Test {
    @BeforeAll
    static void boot(@TempDir Path dir) {
        if (FMLPaths.GAMEDIR.get() == null) FMLPaths.loadAbsolutePaths(dir);
        GameForTests.boot();
    }

    private static ICapabilityProvider answering(String answer) {
        return new ICapabilityProvider() {
            @Override
            public boolean hasCapability(Capability<?> capability, EnumFacing facing) {
                return true;
            }

            @Override
            @SuppressWarnings("unchecked")
            public <T> T getCapability(Capability<T> capability, EnumFacing facing) {
                return (T) answer;
            }
        };
    }

    private static String answerOf(CapabilityDispatcher dispatcher) {
        assertNotNull(dispatcher);
        return dispatcher.getCapability((Capability<String>) null, null);
    }

    /** One handler for each kind of object, all under one name: a handler reached by the wrong kind would fail on the second name. */
    public static class Attaching {
        static final ResourceLocation KEY = new ResourceLocation("lctest", "extra");
        final List<Object> seen = new ArrayList<>();

        private void add(AttachCapabilitiesEvent<?> event, String answer) {
            seen.add(event.getObject());
            event.addCapability(KEY, answering(answer));
        }

        @SubscribeEvent
        public void village(AttachCapabilitiesEvent<Village> event) {
            add(event, "village");
        }

        @SubscribeEvent
        public void chunk(AttachCapabilitiesEvent<Chunk> event) {
            add(event, "chunk");
        }

        @SubscribeEvent
        public void world(AttachCapabilitiesEvent<World> event) {
            add(event, "world");
        }

        @SubscribeEvent
        public void stack(AttachCapabilitiesEvent<ItemStack> event) {
            add(event, "stack");
        }

        @SubscribeEvent
        public void tile(AttachCapabilitiesEvent<TileEntity> event) {
            add(event, "tile");
        }

        @SubscribeEvent
        public void entity(AttachCapabilitiesEvent<Entity> event) {
            add(event, "entity");
        }
    }

    private static World emptyWorld() {
        return new World((net.minecraft.world.level.LevelAccessor) null) {};
    }

    @Test
    void withNothingToAttachAndNoParentThereIsNoDispatcher() throws Exception {
        assertNull(ForgeEventFactory.gatherCapabilities(new Village()));
        assertNull(ForgeEventFactory.gatherCapabilities(Allocated.of(Chunk.class)));
        assertNull(ForgeEventFactory.gatherCapabilities(emptyWorld(), null));
        assertNull(ForgeEventFactory.gatherCapabilities(new ItemStack(Items.STICK), null));
        assertNull(ForgeEventFactory.gatherCapabilities((TileEntity) Allocated.of(TileEntityChest.class)));
        assertNull(ForgeEventFactory.gatherCapabilities((Entity) Allocated.of(EntitySquid.class)));
    }

    @Test
    void aParentAloneMakesADispatcherThatAnswersIt() {
        assertEquals("parent", answerOf(ForgeEventFactory.gatherCapabilities(new ItemStack(Items.STICK), answering("parent"))));
        assertEquals("parent", answerOf(ForgeEventFactory.gatherCapabilities(emptyWorld(), answering("parent"))));
    }

    @Test
    void whatAHandlerAddsIsAnswered() throws Exception {
        Village village = new Village();
        Chunk chunk = Allocated.of(Chunk.class);
        World world = emptyWorld();
        ItemStack stack = new ItemStack(Items.STICK);
        TileEntity tile = Allocated.of(TileEntityChest.class);
        Entity entity = Allocated.of(EntitySquid.class);
        Attaching handler = new Attaching();
        MinecraftForge.EVENT_BUS.register(handler);
        try {
            assertEquals("village", answerOf(ForgeEventFactory.gatherCapabilities(village)));
            assertEquals("chunk", answerOf(ForgeEventFactory.gatherCapabilities(chunk)));
            assertEquals("world", answerOf(ForgeEventFactory.gatherCapabilities(world, null)));
            assertEquals("stack", answerOf(ForgeEventFactory.gatherCapabilities(stack, null)));
            assertEquals("tile", answerOf(ForgeEventFactory.gatherCapabilities(tile)));
            assertEquals("entity", answerOf(ForgeEventFactory.gatherCapabilities(entity)));
            List<Object> asked = List.of(village, chunk, world, stack, tile, entity);
            assertEquals(asked.size(), handler.seen.size());
            for (int i = 0; i < asked.size(); i++) assertSame(asked.get(i), handler.seen.get(i), "the object asked about");
            assertEquals("parent", answerOf(ForgeEventFactory.gatherCapabilities(stack, answering("parent"))), "the parent is asked first");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(handler);
        }
    }
}
