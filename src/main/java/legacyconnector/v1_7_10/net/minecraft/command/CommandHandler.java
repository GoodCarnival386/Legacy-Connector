package legacyconnector.v1_7_10.net.minecraft.command;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.kylebeep.legacyconnector.v1_7_10.bridge.CommandBridge1710;

/** Command registry of a server view: registering adds the command to the modern dispatcher. */
public class CommandHandler implements ICommandManager {
    /** Commands registered before a server exists (mods do it in init); registered when the server starts. */
    private static final List<ICommand> PENDING = new ArrayList<>();
    private final Map<String, ICommand> commands = new LinkedHashMap<>();
    /** 1.7.10's set of the registered commands (mods that replace a command remove it from both by reflection). */
    private final java.util.Set<ICommand> commandSet = new java.util.LinkedHashSet<>();
    /** The game's own commands as mods look them up: the modern dispatcher has them already. */
    private final java.util.Set<ICommand> mcc$views = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    private final net.minecraft.server.MinecraftServer mcc$server;

    public CommandHandler() {
        this(null);
    }

    public CommandHandler(net.minecraft.server.MinecraftServer server) {
        this.mcc$server = server;
    }

    public ICommand registerCommand(ICommand command) {
        mcc$add(command);
        if (mcc$views.contains(command)) return command; // put back by a mod that rebuilt the map
        if (mcc$server != null) CommandBridge1710.register(mcc$server, command);
        else synchronized (PENDING) {
            PENDING.add(command);
        }
        return command;
    }

    private void mcc$add(ICommand command) {
        commands.put(command.getCommandName(), command);
        commandSet.add(command);
        List<?> aliases = command.getCommandAliases();
        if (aliases != null) for (Object alias : aliases) commands.put(String.valueOf(alias), command);
    }

    protected final void mcc$addView(ICommand command) {
        mcc$views.add(command);
        mcc$add(command);
    }

    public static void mcc$flushPending(net.minecraft.server.MinecraftServer server) {
        List<ICommand> todo;
        synchronized (PENDING) {
            todo = new ArrayList<>(PENDING);
            PENDING.clear();
        }
        for (ICommand c : todo) CommandBridge1710.register(server, c);
    }

    @Override
    public int executeCommand(ICommandSender sender, String command) {
        String line = command.startsWith("/") ? command.substring(1) : command;
        String[] parts = line.trim().split(" +");
        ICommand c = commands.get(parts[0]);
        if (mcc$server != null && (c == null || mcc$views.contains(c))) { // the game's or another mod's
            return org.kylebeep.legacyconnector.v1_7_10.bridge.OldCommands1710.run(mcc$server, sender,
                    c instanceof CommandToggleDownfall t ? t.mcc$line(new String[0]) : line.trim());
        }
        String[] args = new String[parts.length - 1];
        System.arraycopy(parts, 1, args, 0, args.length);
        int done = 0;
        try {
            if (c == null) throw new CommandNotFoundException();
            if (!c.canCommandSenderUseCommand(sender)) {
                mcc$tell(sender, "commands.generic.permission");
                return 0;
            }
            int target = CommandBridge1710.usernameIndex(c, args);
            var event = new legacyconnector.v1_7_10.net.minecraftforge.event.CommandEvent(c, sender, args);
            if (legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(event)) {
                if (event.exception != null) throw event.exception;
                return 1;
            }
            if (target < 0) {
                try {
                    c.processCommand(sender, args);
                    done++;
                } catch (CommandException e) {
                    mcc$tell(sender, e.getMessage(), e.getErrorOjbects());
                }
                return done;
            }
            String selector = args[target]; // once for each player it finds
            var players = PlayerSelector.matchPlayers(sender, selector);
            if (players != null) for (var player : players) {
                args[target] = player.getCommandSenderName();
                try {
                    c.processCommand(sender, args);
                    done++;
                } catch (CommandException e) {
                    mcc$tell(sender, e.getMessage(), e.getErrorOjbects());
                }
            }
            args[target] = selector;
        } catch (WrongUsageException e) {
            mcc$tell(sender, "commands.generic.usage", new legacyconnector.v1_7_10.net.minecraft.util.ChatComponentTranslation(e.getMessage(), e.getErrorOjbects()));
        } catch (CommandException e) {
            mcc$tell(sender, e.getMessage(), e.getErrorOjbects());
        } catch (Throwable t) {
            mcc$tell(sender, "commands.generic.exception");
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/Commands").error("Couldn't process command: '{}'", command, t);
        }
        return done;
    }

    private static void mcc$tell(ICommandSender sender, String key, Object... args) {
        var text = new legacyconnector.v1_7_10.net.minecraft.util.ChatComponentTranslation(key, args == null ? new Object[0] : args);
        text.getChatStyle().setColor(legacyconnector.v1_7_10.net.minecraft.util.EnumChatFormatting.RED);
        sender.addChatMessage(text);
    }

    @Override
    public List getPossibleCommands(ICommandSender sender, String prefix) {
        List<String> out = new ArrayList<>();
        for (var e : commands.entrySet()) if (e.getKey().startsWith(prefix) && (sender == null || e.getValue().canCommandSenderUseCommand(sender))) out.add(e.getKey());
        return out;
    }

    @Override
    public List getPossibleCommands(ICommandSender sender) {
        List<ICommand> out = new ArrayList<>();
        for (ICommand c : commandSet) if (sender == null || c.canCommandSenderUseCommand(sender)) out.add(c);
        return out;
    }

    @Override
    public Map getCommands() {
        return commands;
    }
}
