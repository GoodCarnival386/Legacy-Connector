package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.command.CommandBase;
import legacyconnector.v1_12_2.net.minecraft.command.ICommand;
import legacyconnector.v1_12_2.net.minecraft.command.ICommandSender;
import legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A 1.12.2 command that another one unlocks counts as usable from then on. */
class CommandUsable1122Test {
    private static boolean debugging;

    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
    }

    private static ICommand command(String name, boolean debug) {
        return new CommandBase() {
            @Override
            public String getName() {
                return name;
            }

            @Override
            public String getUsage(ICommandSender sender) {
                return "/" + name;
            }

            @Override
            public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
                return !debug || debugging;
            }

            @Override
            public void execute(MinecraftServer server, ICommandSender sender, String[] args) {}
        };
    }

    @Test
    void theAnswerIsAskedEachTime() {
        var source = new CommandSourceStack(CommandSource.NULL, Vec3.ZERO, Vec2.ZERO, null, 2, "@", Component.literal("@"), null, null);
        List<ICommand> commands = List.of(command("debug", false), command("wireframe", true));
        debugging = false;
        assertEquals(Set.of("debug"), CommandBridge1122.usable(source, commands));
        debugging = true;
        assertEquals(Set.of("debug", "wireframe"), CommandBridge1122.usable(source, commands));
    }
}
