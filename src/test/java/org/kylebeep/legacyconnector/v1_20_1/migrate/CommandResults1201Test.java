package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandResultCallback;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.WritableLevelData;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.CommandEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameEvents;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.20.1's answers of {@code Commands.performPrefixedCommand} and {@code performCommand}, from the game's own run of the command. */
class CommandResults1201Test {
    private static final class OwnSource extends CommandSourceStack {
        OwnSource(MinecraftServer server) {
            super(CommandSource.NULL, Vec3.ZERO, Vec2.ZERO, null, 4, "test", Component.literal("test"), server, null);
        }
    }

    private final CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
    private final List<String> order = new ArrayList<>();
    private Commands commands;
    private CommandSourceStack source;
    private GameEvents events;

    @BeforeEach
    void server() throws Exception {
        GameForTests.boot();
        var server = Allocated.of(DedicatedServer.class);
        var rules = new GameRules();
        Allocated.set(server, MinecraftServer.class, "profiler", InactiveProfiler.INSTANCE);
        var level = Allocated.of(ServerLevel.class); // the server asks its overworld for the game rules
        Allocated.set(level, Level.class, "levelData", java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {WritableLevelData.class},
                (p, m, a) -> m.getName().equals("getGameRules") ? rules : null));
        Allocated.set(server, MinecraftServer.class, "levels", java.util.Map.of(Level.OVERWORLD, level));
        commands = Allocated.of(Commands.class);
        Allocated.set(commands, Commands.class, "dispatcher", dispatcher);
        source = new OwnSource(server);
        events = new GameEvents();
        dispatcher.register(Commands.literal("twelve").executes(c -> 12));
        dispatcher.register(Commands.literal("none").executes(c -> 0));
        dispatcher.register(Commands.literal("fail").executes(c -> {
            throw new SimpleCommandExceptionType(Component.literal("no")).create();
        }));
        dispatcher.register(Commands.literal("crash").executes(c -> {
            throw new IllegalStateException("broken");
        }));
        dispatcher.register(Commands.literal("each").fork(dispatcher.getRoot(), c -> List.of(c.getSource(), c.getSource().withPermission(2), c.getSource())));
        dispatcher.register(Commands.literal("as").redirect(dispatcher.getRoot(), c -> c.getSource().withPermission(2)));
        dispatcher.register(Commands.literal("nested").executes(c -> {
            order.add("before");
            int inner = CommandResults1201.performPrefixedCommand(commands, c.getSource(), "each noted");
            order.add("after " + inner);
            return 5;
        }));
        dispatcher.register(Commands.literal("noted").executes(c -> {
            order.add("inner");
            return 40;
        }));
    }

    @AfterEach
    void close() throws Exception {
        events.close();
    }

    private int run(String line) {
        return CommandResults1201.performPrefixedCommand(commands, source, line);
    }

    @Test
    void theNumberOfTheCommandIsTheAnswer() {
        assertEquals(12, run("/twelve"));
        assertEquals(12, run("twelve"));
        assertEquals(12, run("as twelve"));
        assertEquals(0, run("none"));
        assertEquals(12, CommandResults1201.performCommand(commands, dispatcher.parse("twelve", source), "twelve"));
    }

    @Test
    void aFailedOrUnknownCommandAnswersNothing() {
        assertEquals(0, run("fail"));
        assertEquals(0, run("crash"));
        assertEquals(0, run("no such command"));
        assertEquals(0, run("each fail"));
    }

    @Test
    void aForkedCommandAnswersHowManySucceeded() {
        assertEquals(3, run("each twelve"));
    }

    @Test
    void aCommandInsideACommandHasRunWhenItAnswers() {
        assertEquals(5, run("nested"));
        assertEquals(List.of("before", "inner", "inner", "inner", "after 3"), order);
    }

    @Test
    void aCancelledCommandAnswersOne() {
        events.on(CommandEvent.class, e -> {
            if (e.getParseResults().getReader().getString().equals("twelve")) e.setCanceled(true);
        });
        assertEquals(1, run("twelve"));
        assertEquals(3, run("each twelve"));
    }

    @Test
    void theSourceKeepsItsOwnListener() {
        List<Integer> heard = new ArrayList<>();
        CommandResultCallback own = (success, result) -> heard.add(result);
        source = source.withCallback(own);
        assertEquals(12, run("twelve"));
        assertEquals(List.of(12), heard);
        assertSame(own, source.callback());
    }
}
