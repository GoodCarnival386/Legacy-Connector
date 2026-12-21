package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.List;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.functions.CommandFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ServerFunctionManager;

/**
 * 1.20.1 command-function calls whose signatures changed in 1.21.1.
 */
public final class CommandFunctionCompat {
    private CommandFunctionCompat() {}

    /**
     * 1.20.1 accepted a concrete CommandSourceStack; 1.21.1's generic
     * CommandFunction.fromLines erases its source parameter to ExecutionCommandSource.
     * The type bound is satisfied by CommandSourceStack, so keep the old call surface.
     */
    public static CommandFunction<CommandSourceStack> fromLines(
            ResourceLocation id,
            CommandDispatcher<CommandSourceStack> dispatcher,
            CommandSourceStack source,
            List<String> lines) {
        return CommandFunction.fromLines(id, dispatcher, source, lines);
    }

    /**
     * {@code ServerFunctionManager.execute(function, source)} (1.20.1 ran the function at once and answered the number of commands it ran; 1.21.1 runs
     * it at once and answers nothing): the function runs, and the answer is the number of commands in it (0 when it cannot be instantiated, which runs
     * nothing). A command calling another function counts as one, where 1.20.1 also counted the commands of the called function.
     */
    public static int executeForResult(
            ServerFunctionManager manager,
            CommandFunction<CommandSourceStack> function,
            CommandSourceStack source) {
        int commands = commandCount(function, manager.getDispatcher());
        manager.execute(function, source);
        return commands;
    }

    /** The number of commands a function runs at its top level (0 when it cannot be instantiated). */
    static int commandCount(CommandFunction<CommandSourceStack> function, com.mojang.brigadier.CommandDispatcher<CommandSourceStack> dispatcher) {
        try {
            return function.instantiate(null, dispatcher).entries().size();
        } catch (net.minecraft.commands.FunctionInstantiationException e) {
            return 0;
        }
    }

    /**
     * 1.20.1 executed functions synchronously and returned a command count.
     * 1.21.1 queues the work and returns void. Legacy callers that use the old
     * integer result are not rewritten; the transformer only selects this helper
     * when that result is immediately discarded.
     */
    public static void execute(
            ServerFunctionManager manager,
            CommandFunction<CommandSourceStack> function,
            CommandSourceStack source) {
        manager.execute(function, source);
    }
}
