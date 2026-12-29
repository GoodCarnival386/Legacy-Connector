package legacyconnector.v1_12_2.net.minecraftforge.event;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import java.util.function.Consumer;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.client.event.ClientChatEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122;

/** The two factory calls the layer answers through the game's own events: a chat line about to be sent and the start of an item use. */
class ForgeEventFactoryModernAnswers1122Test {
    private static boolean wasShutDown;

    private static java.lang.reflect.Field shutdownField() throws ReflectiveOperationException {
        var field = NeoForge.EVENT_BUS.getClass().getDeclaredField("shutdown");
        field.setAccessible(true);
        return field;
    }

    /** The game bus starts shut down in a unit test and posts nothing. */
    @BeforeAll
    static void bootstrap() throws ReflectiveOperationException {
        GameForTests.living();
        wasShutDown = shutdownField().getBoolean(NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.start();
    }

    @AfterAll
    static void restore() throws ReflectiveOperationException {
        if (wasShutDown) shutdownField().setBoolean(NeoForge.EVENT_BUS, true);
    }

    /** The changed line, or an empty one when a handler cancels it. */
    @Test
    void anOutgoingChatLineIsWhatTheHandlersLeave() {
        var cancel = new boolean[1];
        Consumer<ClientChatEvent> handler = event -> {
            if (!event.getOriginalMessage().equals("answers-line")) return;
            event.setMessage("answers-changed");
            if (cancel[0]) event.setCanceled(true);
        };
        NeoForge.EVENT_BUS.addListener(ClientChatEvent.class, handler);
        try {
            assertEquals("answers-changed", ForgeEventFactory.onClientSendMessage("answers-line"));
            cancel[0] = true;
            assertEquals("", ForgeEventFactory.onClientSendMessage("answers-line"));
        } finally {
            NeoForge.EVENT_BUS.unregister(handler);
        }
    }

    /** The duration the handlers set; -1 when one cancels the use. */
    @Test
    void anItemUseRunsAsLongAsTheHandlersSay() throws ReflectiveOperationException {
        var pig = (EntityLivingBase) EntityBridge1122.wrap(EntityType.PIG.create(BlocksLevel.of(Map.of()).withWorldData()));
        var cancel = new boolean[1];
        Consumer<LivingEntityUseItemEvent.Start> handler = event -> {
            event.setDuration(event.getDuration() + 8);
            if (cancel[0]) event.setCanceled(true);
        };
        NeoForge.EVENT_BUS.addListener(LivingEntityUseItemEvent.Start.class, handler);
        try {
            assertEquals(40, ForgeEventFactory.onItemUseStart(pig, ItemStack.EMPTY, 32));
            cancel[0] = true;
            assertEquals(-1, ForgeEventFactory.onItemUseStart(pig, ItemStack.EMPTY, 32));
        } finally {
            NeoForge.EVENT_BUS.unregister(handler);
        }
    }
}
