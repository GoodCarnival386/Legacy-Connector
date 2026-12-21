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
     * {@code ServerFunctionManager.execute(function, source)} where the 1.20.1 result is used (a spell or item running a data pack function): 1.21.1
     * still runs the function at once but reports no command count, so the answer is 1 when it ran (callers test it for success) and 0 when it threw a
     * command error, which 1.20.1 also reported as nothing run.
     */
    public static int executeForResult(
            ServerFunctionManager manager,
            CommandFunction<CommandSourceStack> function,
            CommandSourceStack source) {
        try {
            manager.execute(function, source);
            return 1;
        } catch (RuntimeException e) {
            if (e.getClass().getName().startsWith("com.mojang.brigadier")) return 0;
            throw e;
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
