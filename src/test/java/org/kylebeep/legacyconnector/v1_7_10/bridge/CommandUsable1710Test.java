package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import legacyconnector.v1_7_10.net.minecraft.command.CommandBase;
import legacyconnector.v1_7_10.net.minecraft.command.ICommand;
import legacyconnector.v1_7_10.net.minecraft.command.ICommandSender;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** A 1.7.10 command that another one unlocks counts as usable from then on. */
class CommandUsable1710Test {
    private static boolean debugging;

    private static ICommand command(String name, boolean debug) {
        return new CommandBase() {
            @Override
            public String getCommandName() {
                return name;
            }

            @Override
            public String getCommandUsage(ICommandSender sender) {
                return "/" + name;
            }

            @Override
            public boolean canCommandSenderUseCommand(ICommandSender sender) {
                return !debug || debugging;
            }

            @Override
            public void processCommand(ICommandSender sender, String[] args) {}
        };
    }

    @Test
    void theAnswerIsAskedEachTime() {
        var source = new CommandSourceStack(CommandSource.NULL, Vec3.ZERO, Vec2.ZERO, null, 2, "@", Component.literal("@"), null, null);
        Set<ICommand> commands = Set.of(command("debug", false), command("wireframe", true));
        debugging = false;
        assertEquals(Set.of("debug"), CommandBridge1710.usable(source, commands));
        debugging = true;
        assertEquals(Set.of("debug", "wireframe"), CommandBridge1710.usable(source, commands));
    }
}
