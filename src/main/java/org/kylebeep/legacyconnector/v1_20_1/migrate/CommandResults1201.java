package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.context.CommandContext;
import java.lang.reflect.Field;
import net.minecraft.commands.CommandResultCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.CommandEvent;
import org.kylebeep.legacyconnector.core.commands.CommandRuns;
import org.kylebeep.legacyconnector.util.Declared;

/**
 * What {@code Commands.performPrefixedCommand} and {@code performCommand} answered up to 1.20.2 (they answer nothing now): the number the command gave, how
 * many of the sources it was run for succeeded where it was forked ({@code execute as @a run ...}), 0 for a command that failed or was none, 1 for one a
 * listener of {@code CommandEvent} cancelled. The command has run when they return, as {@link CommandRuns#atOnce} explains, but for a {@code /function}
 * inside a function: that one comes after the command at work and answers 0, as it did. A function that returns no number of its own counts as 0; 1.20.1
 * answered how many commands it held.
 */
public final class CommandResults1201 {
    private CommandResults1201() {}

    /** One command being run. A source made from its source during the run takes its callback along, also into a command run inside it. */
    private static final class Run implements CommandResultCallback {
        final Run outer = RUNNING.get();
        int succeeded, number;
        boolean cancelled;
        ParseResults<CommandSourceStack> parsed;

        @Override
        public void onResult(boolean success, int result) {
            if (!success || RUNNING.get() != this) return;
            succeeded++;
            number = result;
        }

        int answer() {
            if (cancelled) return 1;
            return succeeded > 0 && parsed != null && forked(parsed) ? succeeded : succeeded > 0 ? number : 0;
        }
    }

    private static final ThreadLocal<Run> RUNNING = new ThreadLocal<>();
    private static boolean listening;

    /** The last listener: what the others left of the command. */
    static void lastWord(CommandEvent event) {
        Run run = RUNNING.get();
        if (run == null || run.parsed != null) return; // the first is the command's own, later ones belong to what it runs
        run.parsed = event.getParseResults();
        run.cancelled = event.isCanceled() && event.getException() == null;
    }

    private static synchronized void listen() {
        if (listening) return;
        listening = true;
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, CommandEvent.class, CommandResults1201::lastWord);
    }

    /** Brigadier's rule: a redirect that forks stands before the command itself. */
    static boolean forked(ParseResults<CommandSourceStack> parsed) {
        CommandContext<CommandSourceStack> at = parsed.getContext().build(parsed.getReader().getString());
        for (; at.getChild() != null; at = at.getChild()) if (at.isForked()) return true;
        return false;
    }

    public static int performPrefixedCommand(Commands commands, CommandSourceStack source, String command) {
        boolean behind = CommandRuns.inFunction()
                && CommandRuns.callsFunction(commands.getDispatcher().parse(command.startsWith("/") ? command.substring(1) : command, source));
        return run(source, behind, () -> commands.performPrefixedCommand(source, command));
    }

    public static int performCommand(Commands commands, ParseResults<CommandSourceStack> parsed, String command) {
        return run(parsed.getContext().getSource(), CommandRuns.inFunction() && CommandRuns.callsFunction(parsed), () -> commands.performCommand(parsed, command));
    }

    private static int run(CommandSourceStack source, boolean behind, Runnable command) {
        listen();
        Run run = new Run();
        CommandResultCallback before = source.callback();
        // the source itself stays, not a copy: a mod's own subclass of it has its own ways to speak
        boolean set = callback(source, CommandResultCallback.chain(before, run));
        RUNNING.set(run);
        try {
            if (behind) CommandRuns.behind(command);
            else CommandRuns.atOnce(command);
        } finally {
            if (run.outer == null) RUNNING.remove();
            else RUNNING.set(run.outer);
            if (set) callback(source, before);
        }
        return run.answer();
    }

    private static volatile Field callback;

    private static boolean callback(CommandSourceStack source, CommandResultCallback to) {
        try {
            Field f = callback;
            if (f == null) {
                f = Declared.field(CommandSourceStack.class, "resultCallback");
                f.setAccessible(true);
                callback = f;
            }
            f.set(source, to);
            return true;
        } catch (ReflectiveOperationException e) {
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/Commands").error("The result of a mod's command is not known: ", e);
            return false;
        }
    }
}
