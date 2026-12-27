package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import org.junit.jupiter.api.Test;

class KeptCommandsTest {
    private static void add(CommandDispatcher<Object> dispatcher, String name, int answer) {
        dispatcher.register(LiteralArgumentBuilder.<Object>literal(name).executes(c -> answer));
    }

    @Test
    void commandsAddedAfterTheStartMoveToTheNextDispatcher() throws CommandSyntaxException {
        KeptCommands<Object> kept = new KeptCommands<>();
        CommandDispatcher<Object> first = new CommandDispatcher<>();
        add(first, "give", 1);
        add(first, "gone", 2);
        kept.starting(first);
        add(first, "oldmod", 7);
        add(first, "shared", 3);
        CommandDispatcher<Object> second = new CommandDispatcher<>();
        add(second, "give", 1);
        add(second, "shared", 4);
        assertEquals(1, kept.rebuilt(first, second));
        assertEquals(7, second.execute("oldmod", new Object()));
        assertEquals(4, second.execute("shared", new Object()));
        assertNull(second.getRoot().getChild("gone"));
        // and again at the reload after that
        CommandDispatcher<Object> third = new CommandDispatcher<>();
        add(third, "give", 1);
        kept.rebuilt(second, third);
        assertEquals(7, third.execute("oldmod", new Object()));
    }

    @Test
    void nothingMovesBeforeTheServerStartsOrAfterItStops() {
        KeptCommands<Object> kept = new KeptCommands<>();
        CommandDispatcher<Object> first = new CommandDispatcher<>();
        add(first, "oldmod", 7);
        assertEquals(0, kept.rebuilt(first, new CommandDispatcher<>()));
        kept.starting(new CommandDispatcher<>());
        kept.stopped();
        assertEquals(0, kept.rebuilt(first, new CommandDispatcher<>()));
    }
}
